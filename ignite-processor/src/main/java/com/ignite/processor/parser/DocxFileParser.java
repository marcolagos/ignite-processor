package com.ignite.processor.parser;

import com.company.fulcrum.proto.common.FileType;
import com.ignite.processor.interfaces.FileParser;
import org.apache.poi.poifs.filesystem.FileMagic;
import org.apache.poi.hwpf.HWPFDocument;
import org.apache.poi.hwpf.extractor.WordExtractor;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.extractor.XWPFWordExtractor;
import org.apache.poi.openxml4j.opc.OPCPackage;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.inject.Inject;
import javax.inject.Singleton;
import java.io.ByteArrayInputStream;
import java.io.IOException;

@Singleton
public class DocxFileParser implements FileParser {
    
    private static final Logger logger = LoggerFactory.getLogger(DocxFileParser.class);

    @Inject
    public DocxFileParser() {
    }

    @Override
    public String parse(byte[] fileData) {
        if (fileData == null || fileData.length == 0) {
            logger.warn("Empty or null file data provided to DOCX parser");
            return "";
        }

        try (ByteArrayInputStream inputStream = new ByteArrayInputStream(fileData)) {
            // Use FileMagic to detect file type
            FileMagic fileMagic = FileMagic.valueOf(inputStream);
            logger.info("Detected file type: {}", fileMagic);
            
            if (fileMagic == FileMagic.OOXML) {
                // Modern OOXML format
                logger.info("Processing as OOXML file");
                
                // Try Apache POI first for standard DOCX files
                try (ByteArrayInputStream docStream = new ByteArrayInputStream(fileData);
                     OPCPackage pkg = OPCPackage.open(docStream);
                     XWPFDocument doc = new XWPFDocument(pkg);
                     XWPFWordExtractor extractor = new XWPFWordExtractor(doc)) {
                    
                    String text = extractor.getText();
                    logger.debug("Successfully parsed DOCX file with POI, extracted {} characters", text.length());
                    return text;
                    
                } catch (Exception e) {
                    // POI failed - use lenient extractor
                    logger.warn("POI failed to parse DOCX ({}), using lenient extractor", e.getMessage());
                    
                    try {
                        String text = LenientDocxTextExtractor.extractText(fileData);
                        logger.info("Lenient extraction successful, extracted {} characters", text.length());
                        return text;
                    } catch (Exception lenientError) {
                        logger.error("Lenient extraction also failed: {}", lenientError.getMessage());
                        throw new RuntimeException("Failed to extract text from DOCX file", lenientError);
                    }
                }
            } else if (fileMagic == FileMagic.OLE2) {
                // Older DOC format
                logger.info("Processing as OLE2/DOC file");
                try (HWPFDocument doc = new HWPFDocument(inputStream);
                     WordExtractor extractor = new WordExtractor(doc)) {
                    
                    String text = extractor.getText();
                    logger.debug("Successfully parsed DOC (legacy) file, extracted {} characters", text.length());
                    return text;
                }
            } else {
                logger.warn("Unsupported file format detected: {}", fileMagic);
                throw new RuntimeException("Unsupported Word document format: " + fileMagic);
            }
        } catch (IOException e) {
            logger.error("Failed to parse Word document: {}", e.getMessage());
            throw new RuntimeException("Failed to parse Word document", e);
        } catch (Exception e) {
            logger.error("Unexpected error while parsing Word document: {}", e.getMessage());
            throw new RuntimeException("Failed to parse Word document", e);
        }
    }

    @Override
    public FileType getSupportedType() {
        return FileType.DOCX;
    }
}