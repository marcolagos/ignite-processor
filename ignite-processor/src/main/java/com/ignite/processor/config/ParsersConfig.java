package com.ignite.processor.config;

import com.ignite.processor.interfaces.BaseConfig;
import lombok.Getter;
import lombok.Setter;

import java.util.Map;

import com.ignite.processor.common.Constants;
import static com.ignite.processor.common.ConfigUtils.transformKeys;

@Getter
@Setter
public class ParsersConfig implements BaseConfig {

    private Map<String, Boolean> parsers;

    public void normalizeKeys() {
        parsers = transformKeys(parsers, Constants.PARSER_SUFFIX);
    }

    public boolean isParserEnabled(String parserClassName) {
        return parsers != null && parsers.getOrDefault(parserClassName.toLowerCase(), false);
    }
    
    @Override
    public void validateConfig() {
        assert parsers != null : "Parsers configuration is required";
        assert !parsers.isEmpty() : "At least one parser must be configured";
        
        boolean hasEnabledParser = parsers.values().stream().anyMatch(enabled -> enabled);
        assert hasEnabledParser : "At least one parser must be enabled";
    }
}
