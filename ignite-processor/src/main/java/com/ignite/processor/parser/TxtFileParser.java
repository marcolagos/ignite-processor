package com.ignite.processor.parser;

import com.company.fulcrum.proto.common.FileType;
import com.ignite.processor.interfaces.FileParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.inject.Inject;
import javax.inject.Singleton;
import java.nio.charset.StandardCharsets;

@Singleton
public class TxtFileParser implements FileParser {
    
    private static final Logger logger = LoggerFactory.getLogger(TxtFileParser.class);

    @Inject
    public TxtFileParser() {
    }

    @Override
    public String parse(byte[] fileData) {
        if (fileData == null || fileData.length == 0) {
            logger.warn("Empty or null file data provided to TXT parser");
            return "";
        }
        String text = new String(fileData, StandardCharsets.UTF_8);
        logger.debug("Successfully parsed TXT document, extracted {} characters", text.length());
        return text;
    }

    @Override
    public FileType getSupportedType() {
        return FileType.TXT;
    }
}
