package com.ignite.processor.service;

import com.ignite.processor.common.Job;
import com.ignite.processor.interfaces.JobLifecycleService;

import javax.inject.Inject;
import javax.inject.Singleton;
import java.time.Duration;
import java.util.logging.Logger;

@Singleton
public class JobLifecycleServiceImpl implements JobLifecycleService {
    private static final Logger logger = Logger.getLogger(JobLifecycleServiceImpl.class.getName());

    @Inject
    public JobLifecycleServiceImpl() {}

    @Override
    public void onJobQueued(Job job) {}

    @Override
    public void onJobStarted(Job job) {
        job.startTimer();
    }

    @Override
    public void onJobDownloaded(Job job) {}

    @Override
    public void onJobParsed(Job job) {}

    @Override
    public void onJobCompleted(Job job) {
        job.stopTimer();
        Duration processingTime = Duration.between(
                job.getProcessingStartTime(),
                job.getProcessingEndTime()
        );
        logger.info(String.format("Job %s completed in %d ms",
                job.getJobRequest().getJobId(),
                processingTime.toMillis()));
    }

    @Override
    public void onJobFailed(Job job, Throwable error) {
        job.stopTimer();
        logger.severe(String.format("Job %s failed: %s",
                job.getJobRequest().getJobId(),
                error.getMessage()));
    }
}