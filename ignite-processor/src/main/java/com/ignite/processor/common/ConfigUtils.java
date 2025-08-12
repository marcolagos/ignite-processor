package com.ignite.processor.common;

import java.util.Map;
import java.util.stream.Collectors;

public final class ConfigUtils {
    
    private ConfigUtils() {
    }
    
    public static Map<String, Boolean> transformKeys(Map<String, Boolean> input, String suffix) {
        if (input == null) {
            return null;
        }
        return input.entrySet().stream()
                .collect(Collectors.toMap(
                        e -> (e.getKey() + suffix).toLowerCase(),
                        Map.Entry::getValue
                ));
    }
}