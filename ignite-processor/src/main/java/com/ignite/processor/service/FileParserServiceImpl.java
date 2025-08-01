package com.ignite.processor.service;

import com.company.fulcrum.proto.common.FileType;
import com.ignite.processor.common.Job;
import com.ignite.processor.interfaces.FileParser;
import com.ignite.processor.interfaces.FileParserService;
import com.ignite.processor.qualifier.CpuExecutor;

import javax.inject.Inject;
import javax.inject.Singleton;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.logging.Logger;

@Singleton
public class FileParserServiceImpl implements FileParserService {
    private static final Logger logger = Logger.getLogger(FileParserServiceImpl.class.getName());

    private final Map<FileType, FileParser> parserMap;
    private final ExecutorService executor;

    @Inject
    public FileParserServiceImpl(
            Map<FileType, FileParser> parserMap,
            @CpuExecutor ExecutorService executor) {
        this.parserMap = parserMap;
        this.executor = executor;
    }

    @Override
    public CompletableFuture<String> parseFile(Job job, byte[] fileData) {
        FileType fileType = job.getJobRequest().getFileType();
        FileParser parser = parserMap.get(fileType);

        if (parser == null) {
            throw new IllegalArgumentException("No parser found for file type: " + fileType);
        }

        logger.info(String.format("Parsing file type %s for job %s",
                fileType, job.getJobRequest().getJobId()));

        return CompletableFuture.supplyAsync(() -> parser.parse(fileData), executor);
    }
}