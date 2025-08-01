package com.ignite.processor.interfaces;

import com.ignite.processor.common.Job;

import java.util.concurrent.CompletableFuture;

public interface FileParserService {
    CompletableFuture<String> parseFile(Job job, byte[] fileData);
}