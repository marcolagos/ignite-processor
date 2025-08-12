package com.ignite.processor.interfaces;

import com.company.fulcrum.proto.common.FileType;
import com.ignite.processor.common.Job;

import java.util.concurrent.CompletableFuture;

public interface FileParserService {
    CompletableFuture<String> parseFile(FileType fileType, byte[] fileData);
}