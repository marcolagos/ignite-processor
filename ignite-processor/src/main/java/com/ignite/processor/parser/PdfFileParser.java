package com.ignite.processor.parser;

import com.company.fulcrum.proto.common.FileType;
import com.ignite.processor.interfaces.FileParser;

import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class PdfFileParser implements FileParser {

    @Inject
    public PdfFileParser() {
    }

    @Override
    public String parse(byte[] fileData) {
        try {
            Thread.sleep(200);
            return "PDF Parser";
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new RuntimeException("PDF parsing interrupted", e);
        }
    }

    @Override
    public FileType getSupportedType() {
        return FileType.PDF;
    }
}
