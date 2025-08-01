package com.ignite.processor.parser;

import com.company.fulcrum.proto.common.FileType;
import com.ignite.processor.interfaces.FileParser;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.pdmodel.fdf.FDFDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.inject.Inject;
import javax.inject.Singleton;
import java.io.ByteArrayInputStream;
import java.io.IOException;

@Singleton
public class PdfFileParser implements FileParser {

    private static final Logger logger = LoggerFactory.getLogger(PdfFileParser.class);

    @Inject
    public PdfFileParser() {
    }

    @Override
    public String parse(byte[] fileData) {
        if (fileData == null || fileData.length == 0) {
            logger.warn("Empty or null file data provided to PDF parser");
            return "";
        }

        try {
            PDDocument document = Loader.loadPDF(fileData);
            PDFTextStripper stripper = new PDFTextStripper();
            String text = stripper.getText(document);
            logger.debug("Successfully parsed PDF document, extracted {} characters", text.length());
            return text;
        } catch (IOException e) {
            logger.error("Failed to parse PDF document", e);
            throw new RuntimeException("Failed to parse PDF document", e);
        }
    }

    @Override
    public FileType getSupportedType() {
        return FileType.PDF;
    }
}
