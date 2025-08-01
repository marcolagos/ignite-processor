package com.ignite.processor;

import com.company.fulcrum.proto.common.JobRequest;
import com.ignite.processor.component.DaggerJobProcessingComponent;
import com.ignite.processor.component.JobOrchestrationComponent;
import com.ignite.processor.interfaces.JobOrchestrationService;

public class IgniteProcessor {
    public static void main(String[] args) {
        JobOrchestrationComponent component = DaggerJobProcessingComponent.create();
        JobOrchestrationService orchestrationService = component.getJobOrchestrationService();
        orchestrationService.start();

        // Submit some test jobs
        for (int i = 0; i < 5; i++) {
            JobRequest jobRequest = JobRequest.newBuilder()
                    .setJobId("job-" + i)
                    .setBucket("test-bucket")
                    .setKey("test-key-" + i)
                    .setFileSizeBytes(1024 * 1024 * 10) // 10MB
                    .build();

            orchestrationService.submitJob(jobRequest);
        }

        try {
            Thread.sleep(10000);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }

        orchestrationService.shutdown();
    }
}