package com.ignite.processor.interfaces;

import com.company.fulcrum.proto.common.JobRequest;

public interface JobOrchestrationService {
    void submitJob(JobRequest jobRequest);
    void start();
    void shutdown();
}
