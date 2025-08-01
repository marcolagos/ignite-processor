this application is a heavy i/o app with s3 downloads, grpc streaming, disk i/o)

There is occasional CPU bound work with apache poi parsing and ocr chunk handling

external dependencies (s3, ocr service, other services)

potentially large files (must be careful with memory)


Two thread pools:
- I/O pool for larger files, downloading, streaming - async I/O
- CPU pool: bounded around number of cores, dedicated to parsing

Things to do and not to do:
1. We DONT want to hold entire files in memory, prefer streaming from S3
to disk or directly to OCR gRPC
2. If we do need disk, store in temp and clean up after processing it
3. Don't download files, faster than you can process them


For communication between parser and ocr, use bidirectional streaming for chunking so OCR service can start processing before I finish sending the entire file
If a gRPC server, handle mulitple stream concurrently (use async stubs and non blocking service methods)

Job Orchestration: jobs arrive from another service via gRPC
- Design a job queue
- place into an internal queue which is bounded
- worker threads pick up jobs and process and report completion

Decouples incoming job load from actual processing cacpity 

S3: retry transient failures, exponential backoff
- if parsing fails, failback to OCR
- if OCR fails, mark job as fiald and notify upstream


MONTIORING
- job queue depth to detect overload
- thread pool usage to detect starvation
- s3 through put and gRPC latency
- Disk usage (if using temp files)


Q&A
- How will I bound the queue length, can I use file size + queue depth?
B. Weighted queue (better for large files)
Weight jobs by estimated resource cost (e.g., file size).
Keep a global “queue weight” (e.g., total size of queued files in MB).
Reject or block if the total weight exceeds a threshold (e.g., 5 GB).

- What size files should I keep in memory and what size should I write directly to disk?
    - Should I compute based on the queued jobs, what I keep and what I put in memory?
    - Should this algorithm aim to prioritize as many jobs as possible (small files) or whoever was first for job (time)
Dynamic algorithm (optional)
Compute availableMemory / queuedJobs
If average memory per job < file size → write to disk.
This way, the system adapts to load.

- What is bidirectional streaming gRPC to OCR service and how does this help?
Both the server and client open streams so that chunks can be sent and results be sent back at same time

- How do I make jobs idempotent?
This is done in forge, doesn't matter if file is processed twice

5. How do I make sure I don’t download faster than I can process?
Sort of done by the above, check in later if running into OOM problems
Principle:
CPU-bound tasks: ≈ number of cores
I/O-bound tasks: much larger because they spend most time waiting
Initial allocation:
cpuThreads = cores (e.g., 8 cores → 8 threads)
ioThreads = cores × 2–4 (e.g., 16–32 threads)
Refine based on load:
If CPU pool is fully busy and queueing → add more CPU threads (up to ~2× cores).
If I/O threads are idle → reduce pool size.
Monitor context switches: too many threads hurt performance.

com.example.app
├── config/            <-- Configuration classes (thread pools, beans, etc.)
├── controller/        <-- gRPC or REST controllers
├── service/           <-- Business logic (job processing, OCR orchestration)
├── queue/             <-- Job queue & workers (producer/consumer)
├── io/                <-- S3 downloaders, parsers, OCR gRPC clients
├── model/             <-- DTOs, job definitions, protobuf-generated code
├── util/              <-- Helpers (streaming, temp files, etc.)
└── Application.java   <-- Spring Boot entrypoint

Application.java – Spring Boot entrypoint (@SpringBootApplication)
ThreadPoolConfig.java – @Configuration class to define CPU/I/O executors and queue beans
QueueConfig.java – Initializes bounded BlockingQueue and consumers (backpressure setup)
WorkerInitializer.java – Starts job consumers on app startup (ApplicationRunner or @PostConstruct)
Job.java – DTO/model representing a parsing job (job ID, file info, metadata)
JobQueue.java – Wrapper around BlockingQueue with enqueue/dequeue logic (handles size + file-weight limits)
JobProcessor.java – Business logic for processing a job (decides local parse vs OCR service)
JobService.java – Orchestrates receiving jobs and pushing them to the queue (used by controllers)
JobController.java – gRPC/REST endpoint for receiving job requests from other services
S3Downloader.java – Streams file chunks from S3 (handles large file streaming vs temp file)
LocalParser.java – Uses Apache POI/PDFBox to parse files locally (CPU-bound tasks)
OcrClient.java – gRPC bidirectional streaming client for sending files to the OCR service
TempFileManager.java – Utility for creating and cleaning up temp files
MonitoringService.java (optional) – Tracks queue depth, thread pool usage, and metrics

Spring's TaskExecutor / Async - thread pool management async jobs, backpressure (bounded queues)
Resilience4j - rate limiting, concurrency limits, retries, backpressure
AWS SDKv2 (async) - s3 streaming
apache commons-io - simple stream / file utlities
grpc-java -official
tika for unified parsing
Micrometer - monitoring

parser-service/
├── Dockerfile
├── docker-compose.yml
├── pom.xml
├── README.md
├── scripts/
│   └── run-local.sh
├── src/
│   ├── main/
│   │   ├── java/com/fulcrum/parser/
│   │   │   ├── ParserServiceApplication.java       # Spring Boot entrypoint
│   │   │
│   │   │   ├── config/                             # Spring beans / configurations
│   │   │   │   ├── GrpcConfig.java                 # gRPC server config (virtual threads)
│   │   │   │   ├── TikaConfig.java                 # Tika setup
│   │   │   │   └── S3Config.java                   # AWS S3 client setup (virtual threads)
│   │   │
│   │   │   ├── grpc/                               # gRPC endpoints
│   │   │   │   └── ParserGrpcService.java          # Handles gRPC calls from Forge
│   │   │
│   │   │   ├── interceptors/                       # gRPC interceptors
│   │   │   │   ├── LoggingInterceptor.java
│   │   │   │   ├── TracingInterceptor.java
│   │   │   │   └── MetadataInterceptor.java
│   │   │
│   │   │   ├── service/                            # Core services
│   │   │   │   ├── TikaTextExtractorService.java   # CPU-bound text extraction (1 thread/core)
│   │   │   │   ├── OcrFallbackService.java         # Virtual-thread OCR fallback call
│   │   │   │   ├── S3FileFetcherService.java       # Virtual-thread S3 streaming
│   │   │   │   └── ParseDecisionService.java       # Decide when to OCR vs return results
│   │   │
│   │   │   ├── model/                              # Internal domain models
│   │   │   │   ├── ParseResult.java
│   │   │   │   └── ParseStatus.java
│   │   │
│   │   │   └── util/
│   │   │       ├── MetricsUtil.java
│   │   │       └── FileUtils.java
│   │   │
│   │   ├── proto/                                  # Fulcrum Proto (imported from fulcrum-proto repo)
│   │   │   └── (generated gRPC/Protobuf code)
│   │   │
│   │   └── resources/
│   │       ├── application.yml
│   │       ├── logback-spring.xml
│   │       └── tika-config.xml
│   │
│   └── test/
│       ├── java/com/fulcrum/parser/
│       │   ├── ParserGrpcServiceTests.java
│       │   ├── TikaTextExtractorServiceTests.java
│       │   ├── OcrFallbackServiceTests.java
│       │   └── S3FileFetcherServiceTests.java
│       └── resources/test-corpus/
│           ├── sample1.pdf
│           └── sample2.docx


1. Bootstrap Project
   1.1 Create Spring Boot project (Java 21, Maven, gRPC, AWS SDK, Tika dependencies).
   1.2 Add fulcrum-proto dependency via GitHub Packages (as we discussed).
   1.3 Add Dockerfile and basic docker-compose.yml for local dev.

Test:

Run mvn spring-boot:run, ensure app starts on gRPC port.

Verify you can import classes from fulcrum-proto.

2. gRPC Infrastructure
   2.1 Create ParserGrpcService.java implementing ParserService from proto.
   2.2 Create a dummy implementation (just return a fake JobResponse).
   2.3 Add gRPC interceptors (LoggingInterceptor, TracingInterceptor).

Test:

Write a small client test to call ProcessJob() and confirm you get a dummy response.

Verify interceptors log the request and inject trace_id correctly.

3. S3 File Fetcher
   3.1 Implement S3FileFetcherService.java:

Use AWS SDK async client with virtual threads.

Expose InputStream getFile(jobId, bucket, key).
3.2 Wire it into ParserGrpcService (just download to disk for now).

Test:

Mock S3 (use LocalStack or Supabase Storage) and verify a known file is downloaded.

Write unit test with temp files for success & failure cases.

4. Tika Text Extraction
   4.1 Implement TikaTextExtractorService.java:

Uses a fixed thread pool (1 per core).

Accepts InputStream or File and returns extracted text.
4.2 Update ParserGrpcService to call it after fetching file.

Test:

Add a test corpus (test/resources/test-corpus/*.pdf) and validate extracted text contains expected strings.

Include edge cases (image-only PDFs → low text density).

5. OCR Fallback Service (gRPC Client)
   5.1 Implement OcrFallbackService.java:

Client streaming to OCR service using OcrInit and OcrChunk.

Streams S3 file → OCR service.
5.2 Hook into ParserGrpcService:

If TikaTextExtractorService returns empty text (or fails criteria), fallback to OCR.

Test:

Mock OCR gRPC service:

One test returns fake OCR text.

One test simulates failure.

Verify parser calls OCR only when extraction fails.

6. Parse Decision Logic
   6.1 Create ParseDecisionService.java:

Encapsulates "Was text extraction good enough?" logic (e.g., word count < threshold → OCR).
6.2 Wire into main flow.

Test:

Unit test thresholds and branching logic.

7. Full Integration Test
   7.1 Run docker-compose: Parser + OCR (mock) + LocalStack (S3).
   7.2 Submit a real JobRequest via gRPC and verify:

Text-only PDF returns Tika output.

Image-only PDF triggers OCR.

Test:

Measure timings and validate JobResponse.success = true.

8. Metrics & Error Handling
   8.1 Add metrics (pages processed, processing time).
   8.2 Handle and map all errors to JobResponse.failure_reason.

Test:

Simulate bad S3 key, bad file, OCR timeouts, etc. Ensure graceful errors.

9. Containerization
   9.1 Finalize Dockerfile and docker-compose.yml.
   9.2 Push image to GitHub Container Registry.

Test:

Run the image standalone, confirm gRPC endpoints work from Forge.











