package com.ignite.processor.config;

import lombok.Getter;
import lombok.Setter;

import java.util.Map;

import static com.ignite.processor.common.ConfigUtils.transformKeys;
import static com.ignite.processor.common.Constants.*;

@Getter
@Setter
public class ParsersConfig {

    private Map<String, Boolean> parsers;

    public void normalizeKeys() {
        parsers = transformKeys(parsers, PARSER_SUFFIX);
    }

    public boolean isParserEnabled(String parserClassName) {
        return parsers != null && parsers.getOrDefault(parserClassName.toLowerCase(), false);
    }
}
