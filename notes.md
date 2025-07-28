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














