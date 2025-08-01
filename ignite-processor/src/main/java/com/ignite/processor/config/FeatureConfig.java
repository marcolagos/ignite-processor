package com.ignite.processor.config;

import lombok.Getter;
import lombok.Setter;

import javax.annotation.PostConstruct;
import java.util.Map;
import java.util.stream.Collectors;
import static com.ignite.processor.common.Constants.*;

@Getter
@Setter
public class FeatureConfig {

    private Map<String, Boolean> services;
    private Map<String, Boolean> parsers;
    private Interceptors interceptors;

    @Getter
    @Setter
    public static class Interceptors {
        private Map<String, Boolean> server;
        private Map<String, Boolean> client;
    }

    @PostConstruct
    public void normalizeKeys() {
        if (parsers != null) {
            parsers = transformKeys(parsers, PARSER_SUFFIX);
        }
        if (services != null) {
            services = transformKeys(services, SERVICE_SUFFIX);
        }
        if (interceptors != null) {
            if (interceptors.server != null) {
                interceptors.server = transformKeys(interceptors.server, SERVER_INTERCEPTOR_SUFFIX);
            }
            if (interceptors.client != null) {
                interceptors.client = transformKeys(interceptors.client, CLIENT_INTERCEPTOR_SUFFIX);
            }
        }
    }

    private Map<String, Boolean> transformKeys(Map<String, Boolean> input, String suffix) {
        return input.entrySet().stream()
                .collect(Collectors.toMap(
                        e -> (e.getKey() + suffix).toLowerCase(),
                        Map.Entry::getValue
                ));
    }

    public boolean isParserEnabled(String parserClassName) {
        return parsers != null && parsers.getOrDefault(parserClassName.toLowerCase(), false);
    }

    public boolean isServiceEnabled(String serviceClassName) {
        return services != null && services.getOrDefault(serviceClassName.toLowerCase(), false);
    }

    public boolean isInterceptorEnabled(String type, String interceptorClassName) {
        if (interceptors == null) return false;

        if ("server".equalsIgnoreCase(type)) {
            return interceptors.server != null &&
                    interceptors.server.getOrDefault(interceptorClassName.toLowerCase(), false);
        } else if ("client".equalsIgnoreCase(type)) {
            return interceptors.client != null &&
                    interceptors.client.getOrDefault(interceptorClassName.toLowerCase(), false);
        }
        return false;
    }
}
