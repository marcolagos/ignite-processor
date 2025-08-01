package com.ignite.processor.service;

import com.ignite.processor.interfaces.ResourceManagerService;
import com.sun.management.OperatingSystemMXBean;

import javax.inject.Inject;
import javax.inject.Singleton;
import java.lang.management.ManagementFactory;
import java.util.concurrent.locks.Condition;
import java.util.concurrent.locks.ReentrantLock;

@Singleton
public class ResourceManagerServiceImpl implements ResourceManagerService {
    private final long maxMemory;

    private long availableMemory;
    private long requestedMemory;

    private final ReentrantLock lock;
    private final Condition requestMemoryIsAvailable;

    @Inject
    public ResourceManagerServiceImpl() {
        this.maxMemory = getMaxMemory();
        this.availableMemory = maxMemory;
        this.requestedMemory = 0;
        this.lock = new ReentrantLock();
        this.requestMemoryIsAvailable = lock.newCondition();
    }

    private long getMaxMemory() {
        long freeHeapMemory = Runtime.getRuntime().freeMemory() + (Runtime.getRuntime().maxMemory() - Runtime.getRuntime().totalMemory());
        OperatingSystemMXBean osBean = (OperatingSystemMXBean) ManagementFactory.getOperatingSystemMXBean();
        long freeSystemMemory = osBean.getFreeMemorySize();
        return Math.min(freeHeapMemory, freeSystemMemory);
    }

    @Override
    public void acquireResources(long bytes) throws InterruptedException {
        if (bytes > maxMemory) {
            throw new IllegalArgumentException("Requested memory " + bytes + " exceeds maximum " + maxMemory);
        }

        lock.lockInterruptibly();
        try {
            while (availableMemory < bytes) {
                requestedMemory = bytes;
                requestMemoryIsAvailable.await();
            }
            availableMemory -= bytes;
        } finally {
            lock.unlock();
        }
    }

    @Override
    public void releaseResources(long bytes) {
        lock.lock();
        try {
            availableMemory += bytes;
            if (availableMemory > requestedMemory) {
                requestMemoryIsAvailable.signal();
            }
        } finally {
            lock.unlock();
        }
    }

    @Override
    public long getAvailableMemory() {
        lock.lock();
        try {
            return availableMemory;
        } finally {
            lock.unlock();
        }
    }

    @Override
    public long getTotalMemory() {
        return maxMemory;
    }
}