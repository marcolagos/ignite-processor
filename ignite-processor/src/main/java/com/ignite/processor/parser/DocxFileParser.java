package com.ignite.processor.parser;

import com.company.denarro.proto.common.FileType;
import com.ignite.processor.interfaces.FileParser;
import com.ignite.processor.parser.helper.ManualDocxTextExtractor;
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
            FileMagic fileMagic = FileMagic.valueOf(inputStream);
            logger.info("Detected file type: {}", fileMagic);
            
            if (fileMagic == FileMagic.OOXML) {
                // Newer docx format
                logger.info("Processing as OOXML file");
                
                try (ByteArrayInputStream docStream = new ByteArrayInputStream(fileData);
                     OPCPackage pkg = OPCPackage.open(docStream);
                     XWPFDocument doc = new XWPFDocument(pkg);
                     XWPFWordExtractor extractor = new XWPFWordExtractor(doc)) {
                    
                    String text = extractor.getText();
                    logger.debug("Successfully parsed DOCX file with POI, extracted {} characters", text.length());
                    return text;
                    
                } catch (Exception e) {
                    // Manual docx extractor
                    logger.warn("Failed to parse DOCX ({}), using manual extractor", e.getMessage());
                    
                    try {
                        String text = ManualDocxTextExtractor.extractText(fileData);
                        logger.info("Manual extraction successful, extracted {} characters", text.length());
                        return text;
                    } catch (Exception manualError) {
                        logger.error("Manual extraction also failed: {}", manualError.getMessage());
                        throw new RuntimeException("Failed to extract text from DOCX file", manualError);
                    }
                }
            } else if (fileMagic == FileMagic.OLE2) {
                // Older doc format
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