package com.ignite.processor;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.RejectedExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

@Timeout(20)
class JobProcessorTest {

    private static final Resources FREE = Resources.of(0, 0);

    private static JobProcessor processor(long memoryBytes, int cpus) {
        return JobProcessor.builder().memoryBytes(memoryBytes).cpus(cpus).build();
    }

    private static void await(CountDownLatch latch) throws InterruptedException {
        assertTrue(latch.await(10, TimeUnit.SECONDS), "timed out waiting");
    }

    private static void awaitAvailable(JobProcessor processor, Resources expected) throws InterruptedException {
        for (int i = 0; i < 1000 && !processor.available().equals(expected); i++) {
            Thread.sleep(5);
        }
        assertEquals(expected, processor.available());
    }

    @Test
    void returnsResultFromVirtualThread() throws Exception {
        try (JobProcessor processor = JobProcessor.create()) {
            assertTrue(processor.submit(() -> Thread.currentThread().isVirtual(), Resources.of(1, 1)).get());
        }
    }

    @Test
    void failsFutureWithOriginalExceptionAndReleasesResources() {
        try (JobProcessor processor = processor(10, 1)) {
            IOException boom = new IOException("boom");
            CompletableFuture<Void> failed = processor.submit(() -> { throw boom; }, Resources.of(10, 1));
            assertSame(boom, assertThrows(ExecutionException.class, failed::get).getCause());
            assertEquals(processor.budget(), processor.available());
        }
    }

    @Test
    void survivesJobThatThrowsError() throws Exception {
        try (JobProcessor processor = processor(10, 1)) {
            CompletableFuture<Void> failed = processor.submit(() -> { throw new StackOverflowError(); }, Resources.of(10, 1));
            assertInstanceOf(StackOverflowError.class, assertThrows(ExecutionException.class, failed::get).getCause());
            assertEquals("ok", processor.submit(() -> "ok", Resources.of(10, 1)).get());
        }
    }

    @Test
    void neverExceedsBudget() {
        AtomicLong memory = new AtomicLong();
        AtomicInteger cpus = new AtomicInteger();
        AtomicBoolean exceeded = new AtomicBoolean();
        AtomicInteger finished = new AtomicInteger();
        Random random = new Random(42);
        JobProcessor processor = processor(100, 4);
        try (processor) {
            for (int i = 0; i < 2000; i++) {
                Resources needs = Resources.of(random.nextInt(101), random.nextInt(5));
                processor.submit(() -> {
                    if (memory.addAndGet(needs.memoryBytes()) > 100 | cpus.addAndGet(needs.cpus()) > 4) {
                        exceeded.set(true);
                    }
                    Thread.sleep(0, 200_000);
                    memory.addAndGet(-needs.memoryBytes());
                    cpus.addAndGet(-needs.cpus());
                    return finished.incrementAndGet();
                }, needs);
            }
        }
        assertFalse(exceeded.get());
        assertEquals(2000, finished.get());
        assertEquals(processor.budget(), processor.available());
    }

    @Test
    void waitsForMemory() throws Exception {
        assertSecondJobWaits(processor(100, 8), Resources.of(60, 1));
    }

    @Test
    void waitsForCpu() throws Exception {
        assertSecondJobWaits(processor(100, 4), Resources.of(1, 3));
    }

    private static void assertSecondJobWaits(JobProcessor processor, Resources needs) throws Exception {
        try (processor) {
            CountDownLatch firstRunning = new CountDownLatch(1);
            CountDownLatch finishFirst = new CountDownLatch(1);
            CountDownLatch secondRunning = new CountDownLatch(1);
            processor.submit(() -> { firstRunning.countDown(); finishFirst.await(); return null; }, needs);
            processor.submit(() -> { secondRunning.countDown(); return null; }, needs);
            await(firstRunning);
            assertFalse(secondRunning.await(100, TimeUnit.MILLISECONDS));
            finishFirst.countDown();
            await(secondRunning);
        }
    }

    @Test
    void ioJobsAreNotLimitedByCores() throws Exception {
        try (JobProcessor processor = processor(1000, 1)) {
            CountDownLatch allRunning = new CountDownLatch(1000);
            List<CompletableFuture<Void>> jobs = new ArrayList<>();
            for (int i = 0; i < 1000; i++) {
                jobs.add(processor.submit(() -> { allRunning.countDown(); await(allRunning); return null; }, Resources.of(1, 0)));
            }
            CompletableFuture.allOf(jobs.toArray(CompletableFuture[]::new)).get();
        }
    }

    @Test
    void largeJobIsNotOvertaken() {
        List<String> order = new CopyOnWriteArrayList<>();
        CountDownLatch release = new CountDownLatch(1);
        try (JobProcessor processor = processor(100, 1)) {
            processor.submit(() -> { release.await(); return null; }, Resources.of(50, 0));
            processor.submit(() -> order.add("large"), Resources.of(100, 0));
            processor.submit(() -> order.add("small"), Resources.of(1, 0));
            release.countDown();
        }
        assertEquals(List.of("large", "small"), order);
    }

    @Test
    void rejectsJobLargerThanBudget() {
        try (JobProcessor processor = processor(100, 2)) {
            assertThrows(IllegalArgumentException.class, () -> processor.submit(() -> null, Resources.of(101, 0)));
            assertThrows(IllegalArgumentException.class, () -> processor.submit(() -> null, Resources.of(0, 3)));
        }
    }

    @Test
    void cancellingRunningJobInterruptsIt() throws Exception {
        try (JobProcessor processor = processor(10, 1)) {
            CountDownLatch running = new CountDownLatch(1);
            CountDownLatch interrupted = new CountDownLatch(1);
            CompletableFuture<Void> job = processor.submit(() -> {
                running.countDown();
                try {
                    Thread.sleep(60_000);
                } catch (InterruptedException e) {
                    interrupted.countDown();
                }
                return null;
            }, Resources.of(10, 1));
            await(running);
            job.cancel(true);
            await(interrupted);
            awaitAvailable(processor, processor.budget());
        }
    }

    @Test
    void cancelledQueuedJobNeverRuns() throws Exception {
        AtomicBoolean ran = new AtomicBoolean();
        CountDownLatch release = new CountDownLatch(1);
        try (JobProcessor processor = processor(10, 1)) {
            processor.submit(() -> { release.await(); return null; }, Resources.of(10, 1));
            CompletableFuture<Void> queued = processor.submit(() -> { ran.set(true); return null; }, Resources.of(10, 1));
            queued.cancel(true);
            release.countDown();
            assertEquals("next", processor.submit(() -> "next", Resources.of(10, 1)).get());
        }
        assertFalse(ran.get());
    }

    @Test
    void timeoutFailsAndInterruptsJob() throws Exception {
        try (JobProcessor processor = JobProcessor.builder().memoryBytes(10).cpus(1).jobTimeout(Duration.ofMillis(50)).build()) {
            CompletableFuture<Void> slow = processor.submit(() -> { Thread.sleep(60_000); return null; }, Resources.of(10, 1));
            assertInstanceOf(TimeoutException.class, assertThrows(ExecutionException.class, slow::get).getCause());
            awaitAvailable(processor, processor.budget());
        }
    }

    @Test
    void timeoutDoesNotCountTimeInQueue() throws Exception {
        try (JobProcessor processor = JobProcessor.builder().memoryBytes(1).cpus(1).jobTimeout(Duration.ofSeconds(1)).build()) {
            List<CompletableFuture<Boolean>> jobs = new ArrayList<>();
            for (int i = 0; i < 5; i++) {
                jobs.add(processor.submit(() -> { Thread.sleep(300); return true; }, Resources.of(1, 1)));
            }
            for (CompletableFuture<Boolean> job : jobs) {
                assertTrue(job.get());
            }
        }
    }

    @Test
    void closeFinishesQueuedJobsThenRejects() {
        AtomicInteger finished = new AtomicInteger();
        JobProcessor processor = processor(1, 1);
        for (int i = 0; i < 20; i++) {
            processor.submit(() -> { Thread.sleep(1); return finished.incrementAndGet(); }, Resources.of(1, 1));
        }
        processor.close();
        assertEquals(20, finished.get());
        assertThrows(RejectedExecutionException.class, () -> processor.submit(() -> null, FREE));
        processor.close(); // closing twice is harmless
    }

    @Test
    void shutdownNowCancelsRunningAndQueuedJobs() throws Exception {
        JobProcessor processor = processor(1, 1);
        CountDownLatch running = new CountDownLatch(1);
        CompletableFuture<Void> active = processor.submit(() -> { running.countDown(); Thread.sleep(60_000); return null; }, Resources.of(1, 1));
        CompletableFuture<Void> queued = processor.submit(() -> null, Resources.of(1, 1));
        await(running);
        processor.shutdownNow();
        assertThrows(CancellationException.class, active::get);
        assertThrows(CancellationException.class, queued::get);
        processor.close();
        assertEquals(processor.budget(), processor.available());
    }

    @Test
    void interruptedCloseCancelsJobsAndReturns() throws Exception {
        JobProcessor processor = processor(1, 1);
        CountDownLatch running = new CountDownLatch(1);
        CompletableFuture<Void> job = processor.submit(() -> { running.countDown(); Thread.sleep(60_000); return null; }, Resources.of(1, 1));
        await(running);
        Thread closer = Thread.ofVirtual().start(processor::close);
        Thread.sleep(50);
        closer.interrupt();
        assertTrue(closer.join(Duration.ofSeconds(10)));
        assertThrows(CancellationException.class, job::get);
    }

    @Test
    void interruptedCloseCancelsQueuedJobs() throws Exception {
        JobProcessor processor = processor(1, 1);
        CountDownLatch running = new CountDownLatch(1);
        processor.submit(() -> { running.countDown(); Thread.sleep(60_000); return null; }, Resources.of(1, 1));
        CompletableFuture<Void> queued = processor.submit(() -> null, Resources.of(1, 1));
        await(running);
        Thread closer = Thread.ofVirtual().start(processor::close);
        Thread.sleep(50);
        closer.interrupt();
        assertTrue(closer.join(Duration.ofSeconds(10)));
        assertThrows(CancellationException.class, queued::get);
    }

    @Test
    void rejectsNegativeResources() {
        assertThrows(IllegalArgumentException.class, () -> Resources.of(-1, 0));
        assertThrows(IllegalArgumentException.class, () -> Resources.of(0, -1));
    }
}
