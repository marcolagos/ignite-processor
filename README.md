# Ignite Processor

A small Java 21 library that runs jobs on virtual threads within a memory and CPU budget. You say what each job needs, and it starts only when that fits. It has no runtime dependencies.

```java
try (JobProcessor processor = JobProcessor.builder()
        .memoryBytes(512L * 1024 * 1024)
        .cpus(4)
        .jobTimeout(Duration.ofMinutes(5))
        .build()) {

    CompletableFuture<String> text =
            processor.submit(() -> parse(file), Resources.of(10 * file.length(), 1));

    CompletableFuture<byte[]> page =
            processor.submit(() -> download(url), Resources.of(1_000_000, 0)); // waits on I/O, so 0 CPUs
}
```

`JobProcessor.create()` uses the heap that is free at that moment and every available core.

## How it works

1. `submit` puts the job in a queue and returns a `CompletableFuture`.
2. One dispatcher thread takes jobs in order and waits until the next one fits in the budget.
3. The job runs on its own virtual thread, then gives its memory and CPU back.

## Good to know

- **Budgets use your estimates.** The library does not measure or cap what a job really uses.
- **Jobs start in order.** A large job at the front holds back smaller ones, so it is never starved.
- **Oversized jobs fail at once.** `submit` throws if a job needs more than the whole budget.
- **Cancelling and timeouts interrupt the job.** Its resources stay reserved until it really stops, so code that ignores interrupts keeps holding them.
- **`close()` waits** for queued and running jobs. `shutdownNow()` cancels them.
- **CPU-heavy jobs share cores with other virtual threads.** If your app needs those to stay responsive, set `cpus` below the core count.

## Build

Requires Java 21 and Maven.

```bash
mvn verify
```
