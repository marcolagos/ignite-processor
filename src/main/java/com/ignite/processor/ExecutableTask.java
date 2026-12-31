package com.ignite.processor;

import java.time.Duration;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

/** A submitted job: the work, what it needs, and the future its caller is holding. */
final class ExecutableTask<T> {

    private final Callable<T> work;
    private final Resources resources;
    private final Duration timeout;
    private final CompletableFuture<T> future = new CompletableFuture<>();
    private volatile Thread worker;

    ExecutableTask(Callable<T> work, Resources resources, Duration timeout) {
        this.work = work;
        this.resources = resources;
        this.timeout = timeout;
        // A cancelled or timed-out future interrupts the job if it is still running.
        future.whenComplete((result, error) -> {
            Thread running = worker;
            if (running != null && running != Thread.currentThread()) {
                running.interrupt();
            }
        });
    }

    Resources resources() {
        return resources;
    }

    CompletableFuture<T> future() {
        return future;
    }

    /** Runs the job. Resources are released before the future completes, so callers see them free. */
    void run(Runnable releaseResources) {
        T result = null;
        Throwable failure = null;
        // Set before checking the future, so a concurrent cancel is seen here or interrupts this thread.
        worker = Thread.currentThread();
        try {
            if (!future.isDone()) {
                if (timeout != null) {
                    future.orTimeout(timeout.toNanos(), TimeUnit.NANOSECONDS);
                }
                result = work.call();
            }
        } catch (Throwable t) {
            failure = t;
        } finally {
            worker = null;
            releaseResources.run();
        }
        if (failure == null) {
            future.complete(result);
        } else {
            future.completeExceptionally(failure);
        }
    }
}
