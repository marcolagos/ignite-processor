package com.ignite.processor.config;

import com.ignite.processor.interfaces.BaseConfig;
import lombok.Getter;
import lombok.Setter;

import java.util.Map;

import com.ignite.processor.common.Constants;
import static com.ignite.processor.common.ConfigUtils.transformKeys;

@Getter
@Setter
public class ServicesConfig implements BaseConfig {

    private Map<String, Boolean> services;

    public void normalizeKeys() {
        services = transformKeys(services, Constants.SERVICE_SUFFIX);
    }

    public boolean isServiceEnabled(String serviceClassName) {
        return services != null && services.getOrDefault(serviceClassName.toLowerCase(), false);
    }
    
    @Override
    public void validateConfig() {
        assert services != null : "Services configuration is required";
        assert !services.isEmpty() : "At least one service must be configured";
        
        boolean hasEnabledService = services.values().stream().anyMatch(enabled -> enabled);
        assert hasEnabledService : "At least one service must be enabled";
    }
}
