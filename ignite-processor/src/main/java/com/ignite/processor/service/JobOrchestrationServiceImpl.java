package com.ignite.processor.service;

import com.company.fulcrum.proto.common.JobRequest;
import com.company.fulcrum.proto.common.JobResponse;
import com.ignite.processor.common.Job;
import com.ignite.processor.interfaces.JobOrchestrationService;
import com.ignite.processor.interfaces.JobProcessingService;
import com.ignite.processor.interfaces.Scheduler;
import com.ignite.processor.common.ExecutableTask;

import javax.inject.Inject;
import javax.inject.Singleton;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

@Singleton
public class JobOrchestrationServiceImpl implements JobOrchestrationService {

    private final Scheduler<Job> jobScheduler;
    private final JobProcessingService jobProcessingService;

    @Inject
    public JobOrchestrationServiceImpl(Scheduler<Job> scheduler, JobProcessingService jobProcessingService) {
        this.jobScheduler = scheduler;
        this.jobProcessingService = jobProcessingService;
    }

    @Override
    public CompletableFuture<Job> submitJobRequest(JobRequest jobRequest) {
        Job job = new Job(jobRequest);
        CompletableFuture<Job> future = new CompletableFuture<>();
        ExecutableTask<Job> task = new ExecutableTask<>(
                job,
                j -> {
                    try {
                        this.jobProcessingService.processJob(j);
                        future.complete(j);
                    } catch (Exception e) {
                        j.failed();
                        future.completeExceptionally(e);
                    }
                },
                job.getEstimatedMemoryUsage()
        );

        this.jobScheduler.submitTask(task);
        return future.orTimeout(300, TimeUnit.SECONDS); // TODO: Read from a config file
    }

    @Override
    public void start() {
        jobScheduler.start();
    }

    @Override
    public void shutdown() {
        jobScheduler.shutdown();
    }
}