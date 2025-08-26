package com.ignite.processor.interfaces;

import com.company.denarro.proto.common.FileType;

public interface FileParser {
    String parse(byte[] fileData);
    FileType getSupportedType();
}
