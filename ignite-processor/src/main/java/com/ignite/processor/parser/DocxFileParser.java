package com.ignite.processor.parser;

import com.company.fulcrum.proto.common.FileType;
import com.ignite.processor.interfaces.FileParser;
import org.apache.poi.xwpf.usermodel.XWPFDocument;
import org.apache.poi.xwpf.usermodel.XWPFParagraph;
import org.apache.poi.xwpf.usermodel.XWPFTable;
import org.apache.poi.xwpf.usermodel.XWPFTableRow;
import org.apache.poi.xwpf.usermodel.XWPFTableCell;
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
        
        try (ByteArrayInputStream inputStream = new ByteArrayInputStream(fileData);
             XWPFDocument document = new XWPFDocument(inputStream)) {
            
            StringBuilder text = new StringBuilder();

            for (XWPFParagraph paragraph : document.getParagraphs()) {
                String paragraphText = paragraph.getText();
                if (paragraphText != null && !paragraphText.isEmpty()) {
                    text.append(paragraphText).append("\n");
                }
            }

            for (XWPFTable table : document.getTables()) {
                for (XWPFTableRow row : table.getRows()) {
                    for (XWPFTableCell cell : row.getTableCells()) {
                        String cellText = cell.getText();
                        if (cellText != null && !cellText.isEmpty()) {
                            text.append(cellText).append("\t");
                        }
                    }
                    text.append("\n");
                }
            }
            
            String result = text.toString();
            logger.debug("Successfully parsed DOCX document, extracted {} characters", result.length());
            return result;
            
        } catch (IOException e) {
            logger.error("Failed to parse DOCX document", e);
            throw new RuntimeException("Failed to parse DOCX document", e);
        }
    }

    @Override
    public FileType getSupportedType() {
        return FileType.DOCX;
    }
}