package com.ignite.processor.config;

import lombok.Getter;
import lombok.Setter;

import java.util.Map;

import static com.ignite.processor.common.ConfigUtils.transformKeys;
import static com.ignite.processor.common.Constants.*;

@Getter
@Setter
public class ServicesConfig {

    private Map<String, Boolean> services;

    public void normalizeKeys() {
        services = transformKeys(services, SERVICE_SUFFIX);
    }

    public boolean isServiceEnabled(String serviceClassName) {
        return services != null && services.getOrDefault(serviceClassName.toLowerCase(), false);
    }
}
