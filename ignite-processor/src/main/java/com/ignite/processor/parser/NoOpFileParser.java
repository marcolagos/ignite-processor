package com.ignite.processor.parser;

import com.company.denarro.proto.common.FileType;
import com.company.denarro.proto.common.JobRequest;
import com.ignite.processor.fallback.NoOpFallbackProxy;
import com.ignite.processor.interfaces.FileParser;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.inject.Inject;

public class NoOpFileParser implements FileParser {

    private static final Logger logger = LoggerFactory.getLogger(NoOpFileParser.class);

    @Inject
    public NoOpFileParser() {
        logger.info("NoOp file parser initialized");
    }

    @Override
    public String parse(byte[] fileData) {
        logger.debug("NoOp file parser - returning empty text");
        return "";
    }

    @Override
    public FileType getSupportedType() {
        return FileType.NOOP;
    }
}
