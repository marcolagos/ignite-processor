package com.ignite.processor.parser;

import com.company.fulcrum.proto.common.FileType;
import com.ignite.processor.interfaces.FileParser;

import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class TxtFileParser implements FileParser {

    @Inject
    public TxtFileParser() {
    }

    @Override
    public String parse(byte[] fileData) {
        try {
            Thread.sleep(200);
            return "TXT Parser";
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("TXT parsing interrupted", e);
        }
    }

    @Override
    public FileType getSupportedType() {
        return FileType.TXT;
    }
}
