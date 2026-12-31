package com.ignite.processor;

import java.time.Duration;
import java.util.Objects;
import java.util.Set;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.locks.ReentrantLock;

/**
 * Runs jobs on virtual threads, starting each one only when its memory and CPU fit in the budget.
 *
 * <p>Jobs start in the order they were submitted. A large job at the front of the queue holds back
 * the jobs behind it until it fits, so it can never be starved by a stream of small ones.
 *
 * <p>The budget is bookkeeping based on the estimates given to {@link #submit}. It does not measure
 * or cap what a job really uses.
 */
public final class JobProcessor implements AutoCloseable {

    /** Queued by {@link #close} to tell the dispatcher that no more jobs are coming. */
    private static final ExecutableTask<Void> STOP = new ExecutableTask<>(() -> null, Resources.of(0, 0), null);

    private final ResourceManager resourceManager;
    private final Duration jobTimeout;
    private final BlockingQueue<ExecutableTask<?>> queue = new LinkedBlockingQueue<>();
    private final Set<ExecutableTask<?>> unfinished = ConcurrentHashMap.newKeySet();
    private final ExecutorService workers =
            Executors.newThreadPerTaskExecutor(Thread.ofVirtual().name("ignite-job-", 0).factory());
    private final Thread dispatcher;

    private final ReentrantLock submitLock = new ReentrantLock();
    private boolean closed;

    private JobProcessor(Resources budget, Duration jobTimeout) {
        this.resourceManager = new ResourceManager(budget);
        this.jobTimeout = jobTimeout;
        // A platform thread, so CPU-heavy jobs filling the virtual thread carriers cannot delay it.
        this.dispatcher = Thread.ofPlatform().daemon().name("ignite-dispatcher").start(this::dispatch);
    }

    /** A processor with the default budget: the heap that is free now, and every available core. */
    public static JobProcessor create() {
        return builder().build();
    }

    public static Builder builder() {
        return new Builder();
    }

    /**
     * Queues a job and returns a future for its result.
     *
     * <p>If the job throws, the future fails with that exception. Cancelling the future skips the job
     * if it is still queued and interrupts it if it is running. Its resources stay reserved until it
     * really stops.
     *
     * @throws IllegalArgumentException   if the job needs more than the whole budget
     * @throws RejectedExecutionException if the processor is closed
     */
    public <T> CompletableFuture<T> submit(Callable<T> work, Resources resources) {
        Objects.requireNonNull(work, "work");
        Objects.requireNonNull(resources, "resources");
        if (!resources.fitsWithin(budget())) {
            throw new IllegalArgumentException("Job needs " + resources + " but the whole budget is " + budget());
        }
        ExecutableTask<T> task = new ExecutableTask<>(work, resources, jobTimeout);
        submitLock.lock();
        try {
            if (closed) {
                throw new RejectedExecutionException("JobProcessor is closed");
            }
            unfinished.add(task);
            queue.add(task);
        } finally {
            submitLock.unlock();
        }
        return task.future();
    }

    /** The total budget. */
    public Resources budget() {
        return resourceManager.budget();
    }

    /** The part of the budget not reserved by running jobs right now. */
    public Resources available() {
        return resourceManager.available();
    }

    /**
     * Stops accepting jobs and waits for every queued and running job to finish. If the calling thread
     * is interrupted while waiting, the remaining jobs are cancelled as in {@link #shutdownNow}.
     */
    @Override
    public void close() {
        stopAccepting();
        boolean interrupted = false;
        boolean finished = false;
        while (!finished) {
            try {
                dispatcher.join(); // every queued job has been started or skipped
                workers.shutdown();
                finished = workers.awaitTermination(1, TimeUnit.DAYS);
            } catch (InterruptedException e) {
                interrupted = true;
                shutdownNow();
            }
        }
        if (interrupted) {
            Thread.currentThread().interrupt();
        }
    }

    /** Stops accepting jobs, drops the queued ones and interrupts the running ones. Does not wait. */
    public void shutdownNow() {
        stopAccepting();
        unfinished.forEach(task -> task.future().cancel(true));
    }

    private void stopAccepting() {
        submitLock.lock();
        try {
            if (!closed) {
                closed = true;
                queue.add(STOP);
            }
        } finally {
            submitLock.unlock();
        }
    }

    private void dispatch() {
        while (true) {
            ExecutableTask<?> task;
            try {
                task = queue.take();
            } catch (InterruptedException e) {
                continue; // nothing interrupts this thread on purpose; STOP is what ends it
            }
            if (task == STOP) {
                return;
            }
            if (task.future().isDone()) { // cancelled while queued
                unfinished.remove(task);
                continue;
            }
            resourceManager.acquire(task.resources());
            try {
                workers.execute(() -> task.run(() -> finish(task)));
            } catch (Throwable t) { // could not start a thread; fail this job and keep going
                finish(task);
                task.future().completeExceptionally(t);
            }
        }
    }

    private void finish(ExecutableTask<?> task) {
        resourceManager.release(task.resources());
        unfinished.remove(task);
    }

    public static final class Builder {

        private long memoryBytes = freeHeap();
        private int cpus = Runtime.getRuntime().availableProcessors();
        private Duration jobTimeout;

        private Builder() {}

        /** Memory that running jobs may reserve between them. Defaults to the heap that is free now. */
        public Builder memoryBytes(long memoryBytes) {
            this.memoryBytes = memoryBytes;
            return this;
        }

        /** Cores that running jobs may reserve between them. Defaults to every available core. */
        public Builder cpus(int cpus) {
            this.cpus = cpus;
            return this;
        }

        /**
         * How long a job may run, not counting time in the queue. After that its future fails with a
         * {@link java.util.concurrent.TimeoutException} and it is interrupted. Defaults to no limit.
         */
        public Builder jobTimeout(Duration jobTimeout) {
            if (jobTimeout.isNegative() || jobTimeout.isZero()) {
                throw new IllegalArgumentException("jobTimeout must be positive: " + jobTimeout);
            }
            this.jobTimeout = jobTimeout;
            return this;
        }

        public JobProcessor build() {
            return new JobProcessor(Resources.of(memoryBytes, cpus), jobTimeout);
        }

        private static long freeHeap() {
            Runtime runtime = Runtime.getRuntime();
            return runtime.maxMemory() - (runtime.totalMemory() - runtime.freeMemory());
        }
    }
}
