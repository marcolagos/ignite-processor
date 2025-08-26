package com.ignite.processor.interfaces;

import com.company.denarro.proto.common.JobRequest;
import com.ignite.processor.common.Job;

import java.util.concurrent.CompletableFuture;

public interface JobOrchestrationService {
    CompletableFuture<Job> submitJobRequest(JobRequest jobRequest);
    void start();
    void shutdown();
}
