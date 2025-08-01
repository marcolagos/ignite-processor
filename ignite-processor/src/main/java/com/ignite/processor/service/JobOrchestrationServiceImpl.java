package com.ignite.processor.service;

import com.company.fulcrum.proto.common.JobRequest;
import com.ignite.processor.common.Job;
import com.ignite.processor.interfaces.JobOrchestrationService;
import com.ignite.processor.interfaces.JobProcessingService;
import com.ignite.processor.interfaces.Scheduler;
import com.ignite.processor.common.ExecutableTask;

public class JobOrchestrationServiceImpl implements JobOrchestrationService {

    private final Scheduler<Job> jobScheduler;
    private final JobProcessingService jobProcessingService;

    public JobOrchestrationServiceImpl(Scheduler<Job> scheduler, JobProcessingService jobProcessingService) {
        this.jobScheduler = scheduler;
        this.jobProcessingService = jobProcessingService;
    }

    @Override
    public void submitJob(JobRequest jobRequest) {
        Job job = new Job(jobRequest);
        ExecutableTask<Job> task = new ExecutableTask<>(
            job, this.jobProcessingService::processJob, job.getEstimatedMemoryUsage()
        );
        this.jobScheduler.submitTask(task);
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