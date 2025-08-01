package com.ignite.processor.service;

import com.ignite.processor.interfaces.ResourceManagerService;

import javax.inject.Inject;
import javax.inject.Singleton;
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
    public ResourceManagerServiceImpl(long maxMemory) {
        this.maxMemory = maxMemory;
        this.availableMemory = maxMemory;
        this.requestedMemory = 0;
        this.lock = new ReentrantLock();
        this.requestMemoryIsAvailable = lock.newCondition();
    }

    @Override
    public void acquireResources(long bytes) {
        if (bytes > maxMemory) {
            throw new IllegalArgumentException("Requested memory " + bytes + " exceeds maximum " + maxMemory);
        }

        lock.lock();
        try {
            while (availableMemory < bytes) {
                requestedMemory = bytes;
                requestMemoryIsAvailable.await();
            }
            availableMemory -= bytes;
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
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
                requestMemoryIsAvailable.signalAll();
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