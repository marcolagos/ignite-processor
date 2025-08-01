package com.ignite.processor.service;

import com.ignite.processor.common.Job;
import com.ignite.processor.interfaces.DatabaseService;
import com.ignite.processor.interfaces.FileParserService;
import com.ignite.processor.interfaces.JobProcessingService;

import javax.inject.Inject;
import javax.inject.Singleton;
import java.util.concurrent.CompletionException;

@Singleton
public class JobProcessingServiceImpl implements JobProcessingService {

    private final DatabaseService databaseService;
    private final FileParserService fileParserService;

    @Inject
    public JobProcessingServiceImpl(DatabaseService databaseService, FileParserService fileParserService) {
        this.databaseService = databaseService;
        this.fileParserService = fileParserService;
    }

    @Override
    public void processJob(Job job) throws InterruptedException {
        job.startTimer();
        byte[] fileData = databaseService.download(job);

        try {
            fileParserService.parseFile(job, fileData).join();
        } catch (CompletionException e) {
            job.setJobStatus(false);
            throw new RuntimeException("Parsing failed", e.getCause());
        } finally {
            job.stopTimer();
        }
    }
}

