package com.ignite.processor.interfaces;

import com.ignite.processor.common.Job;

public interface JobProcessingService {
    void processJob(Job job) throws InterruptedException;
}
