package com.ignite.processor.interfaces;

import com.company.fulcrum.proto.common.FileType;

public interface FileParser {
    String parse(byte[] fileData);
    FileType getSupportedType();
}
