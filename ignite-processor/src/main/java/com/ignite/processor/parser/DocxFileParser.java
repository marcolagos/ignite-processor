package com.ignite.processor.parser;

import com.company.fulcrum.proto.common.FileType;
import com.ignite.processor.interfaces.FileParser;

import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class DocxFileParser implements FileParser {

    @Inject
    public DocxFileParser() {
    }

    @Override
    public String parse(byte[] fileData) {
        // Simulate DOCX parsing
        try {
            Thread.sleep(150); // Simulate CPU-intensive parsing
            return "DOCX Parser";
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("DOCX parsing interrupted", e);
        }
    }

    @Override
    public FileType getSupportedType() {
        return FileType.DOCX;
    }
}