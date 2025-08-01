package com.ignite.processor.interfaces;

import com.ignite.processor.common.Job;

public interface JobLifecycleService {
    void onJobQueued(Job job);
    void onJobStarted(Job job);
    void onJobDownloaded(Job job);
    void onJobParsed(Job job);
    void onJobCompleted(Job job);
    void onJobFailed(Job job, Throwable error);
}
