package com.ignite.processor.interfaces;

public interface ResourceManagerService {
    void acquireResources(long bytes) throws InterruptedException;
    void releaseResources(long bytes);
    long getAvailableMemory();
    long getTotalMemory();
}
