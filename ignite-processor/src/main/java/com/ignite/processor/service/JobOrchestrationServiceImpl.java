package com.ignite.processor.service;

import com.company.fulcrum.proto.common.JobRequest;
import com.ignite.processor.common.Job;
import com.ignite.processor.config.AppConfig;
import com.ignite.processor.interfaces.JobOrchestrationService;
import com.ignite.processor.interfaces.JobProcessingService;
import com.ignite.processor.interfaces.Scheduler;
import com.ignite.processor.common.ExecutableTask;

import javax.inject.Inject;
import javax.inject.Singleton;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeUnit;

@Singleton
public class JobOrchestrationServiceImpl implements JobOrchestrationService {

    private final Scheduler<Job> jobScheduler;
    private final JobProcessingService jobProcessingService;
    private final AppConfig appConfig;

    @Inject
    public JobOrchestrationServiceImpl(Scheduler<Job> scheduler, JobProcessingService jobProcessingService, AppConfig appConfig) {
        this.jobScheduler = scheduler;
        this.jobProcessingService = jobProcessingService;
        this.appConfig = appConfig;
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
                        j.setJobStatus(false);
                        Throwable rootCause = (e instanceof CompletionException && e.getCause() != null)
                                ? e.getCause()
                                : e;
                        future.completeExceptionally(rootCause);
                    }
                },
                job.getEstimatedMemoryUsage()
        );

        this.jobScheduler.submitTask(task);
        return future.orTimeout(appConfig.getJob().getTaskExecutionTimeout(), TimeUnit.SECONDS);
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