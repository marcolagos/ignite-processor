package com.ignite.processor.service;

import com.ignite.processor.common.Job;
import com.ignite.processor.interfaces.DatabaseService;
import com.ignite.processor.interfaces.FileParserService;
import com.ignite.processor.interfaces.JobProcessingService;

import javax.inject.Inject;
import javax.inject.Singleton;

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
    public void processJob(Job job) {
        try {
            byte[] fileData = databaseService.download(job);
            fileParserService.parseFile(job, fileData);
            // TODO: clear fileData + return text by building JobResponse
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }

    }
}
