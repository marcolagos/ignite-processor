package com.ignite.processor.service;

import com.ignite.processor.interfaces.ResourceManagerService;
import com.ignite.processor.interfaces.Scheduler;
import com.ignite.processor.qualifier.IoExecutor;
import com.ignite.processor.common.ExecutableTask;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.inject.Inject;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.ExecutorService;

public class ResourceManagedScheduler<T> implements Scheduler<T> {

    private static final Logger logger = LoggerFactory.getLogger(ResourceManagedScheduler.class);

    private final BlockingQueue<ExecutableTask<T>> taskQueue;
    private final ResourceManagerService resourceManagerService;
    private final ExecutorService executor;
    private volatile boolean shutdown = false;
    private Thread dispatcherThread;

    @Inject
    public ResourceManagedScheduler(
            BlockingQueue<ExecutableTask<T>> taskQueue,
            ResourceManagerService resourceManagerService,
            @IoExecutor ExecutorService executor
    ) {
        this.taskQueue = taskQueue;
        this.resourceManagerService = resourceManagerService;
        this.executor = executor;
    }

    public void start() {
        dispatcherThread = Thread.ofVirtual().start(this);
    }

    public void shutdown() {
        shutdown = true;
        dispatcherThread.interrupt();
    }

    @Override
    public void submitTask(ExecutableTask<T> task) {
        try {
            taskQueue.put(task);
        } catch (InterruptedException e) {
            // should never happen with unbounded queue
            Thread.currentThread().interrupt();
            throw new RuntimeException(e);
        }
    }

    @Override
    public void run() {
        while (!shutdown) {
            try {
                ExecutableTask<T> task = taskQueue.take();
                resourceManagerService.acquireResources(task.getEstimatedMemoryUsage());
                executor.submit(() -> executeTask(task));
            } catch (InterruptedException e) {
                if (shutdown) break;
            } catch (Exception e) {
                logger.error("Unexpected error in dispatcher loop", e);
            }
        }
    }

    private void executeTask(ExecutableTask<T> task) {
        try {
            task.process();
        } finally {
            resourceManagerService.releaseResources(task.getEstimatedMemoryUsage());
        }
    }
}
