package com.ignite.processor.config;

import lombok.Getter;
import lombok.Setter;
import java.util.Map;

import static com.ignite.processor.common.ConfigUtils.transformKeys;
import static com.ignite.processor.common.Constants.CLIENT_INTERCEPTOR_SUFFIX;
import static com.ignite.processor.common.Constants.REQUEST_BUILDER_SUFFIX;

@Getter
@Setter
public class FallbackConfig {

    private boolean enabled;
    private int minTextThreshold;
    private String builder;
    private Client client;

    @Getter
    @Setter
    public static class Client {
        private Grpc grpc;
        private Map<String, Boolean> interceptors;

        @Getter
        @Setter
        public static class Grpc {
            private int timeoutSeconds;
        }

        public void normalizeKeys() {
            interceptors = transformKeys(interceptors, CLIENT_INTERCEPTOR_SUFFIX);
        }

        public boolean isInterceptorEnabled(String interceptorClassName) {
            return interceptors != null &&
                    interceptors.getOrDefault(interceptorClassName.toLowerCase(), false);
        }
    }

    public void normalizeKeys() {
        if (client != null) {
            client.normalizeKeys();
        }
        if (builder != null) {
            builder = (builder + REQUEST_BUILDER_SUFFIX).toLowerCase();
        }
    }

    public boolean isClientInterceptorEnabled(String interceptorClassName) {
        return client != null && client.isInterceptorEnabled(interceptorClassName);
    }
}
