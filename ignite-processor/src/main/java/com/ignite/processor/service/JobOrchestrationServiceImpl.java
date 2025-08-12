package com.ignite.processor.service;

import com.company.fulcrum.proto.common.JobRequest;
import com.ignite.processor.common.Job;
import com.ignite.processor.config.AppConfig;
import com.ignite.processor.interfaces.JobOrchestrationService;
import com.ignite.processor.interfaces.JobProcessingService;
import com.ignite.processor.interfaces.Scheduler;
import com.ignite.processor.common.ExecutableTask;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.inject.Inject;
import javax.inject.Singleton;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.concurrent.TimeUnit;

@Singleton
public class JobOrchestrationServiceImpl implements JobOrchestrationService {

    private static final Logger logger = LoggerFactory.getLogger(JobOrchestrationServiceImpl.class);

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
        CompletableFuture<Job> jobFuture = new CompletableFuture<>();
        ExecutableTask<Job> task = new ExecutableTask<>(
                job,
                j -> {
                    try {
                        this.jobProcessingService.processJob(j);
                        jobFuture.complete(j);
                    } catch (Exception e) {
                        j.setJobStatus(false);
                        Throwable rootCause = (e instanceof CompletionException && e.getCause() != null)
                                ? e.getCause()
                                : e;
                        jobFuture.completeExceptionally(rootCause);
                    }
                },
                job.getEstimatedMemoryUsage()
        );

        this.jobScheduler.submitTask(task);
        return jobFuture
                .orTimeout(appConfig.getJob().getTaskExecutionTimeoutSeconds(), TimeUnit.SECONDS)
                .exceptionally(ex -> {
                    // always logs errors, no need to log within process job - just try/catch and throw
                    logger.error("Job failed: {}", ex.getMessage(), ex);
                    throw new CompletionException(ex);
                });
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