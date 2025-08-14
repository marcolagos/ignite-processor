package com.ignite.processor.config;

import lombok.Getter;
import lombok.Setter;
import java.util.Map;

import static com.ignite.processor.common.ConfigUtils.transformKeys;
import static com.ignite.processor.common.Constants.CLIENT_INTERCEPTOR_SUFFIX;
import static com.ignite.processor.common.Constants.REQUEST_BUILDER_SUFFIX;
import static com.ignite.processor.common.Constants.PARSER_SUFFIX;

@Getter
@Setter
public class FallbackConfig implements BaseConfig {
    
    private int minTextThreshold;
    private Local local;
    private Remote remote;

    @Getter
    @Setter
    public static class Local {
        private boolean enabled;
        private String parser;
        
        public void normalizeKeys() {
            if (parser != null) {
                parser = (parser + PARSER_SUFFIX).toLowerCase();
            }
        }
        
        public void validateConfig() {
            if (enabled) {
                assert parser != null && !parser.isEmpty() : "Local fallback parser must be specified when local fallback is enabled";
            }
        }
    }
    
    @Getter
    @Setter
    public static class Remote {
        private boolean enabled;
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
                private int shutdownGracePeriodSeconds;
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
        
        public void validateConfig() {
            if (enabled) {
                assert builder != null && !builder.isEmpty() : "Remote fallback builder must be specified when remote fallback is enabled";
                if (client != null && client.getGrpc() != null) {
                    assert client.getGrpc().getTimeoutSeconds() > 0 : "Client gRPC timeout must be positive";
                    assert client.getGrpc().getShutdownGracePeriodSeconds() > 0 : "Client gRPC shutdown grace period must be positive";
                }
            }
        }
        
        public boolean isClientInterceptorEnabled(String interceptorClassName) {
            return client != null && client.isInterceptorEnabled(interceptorClassName);
        }
    }

    public void normalizeKeys() {
        if (local != null) {
            local.normalizeKeys();
        }
        if (remote != null) {
            remote.normalizeKeys();
        }
    }
    
    public boolean isRemoteEnabled() {
        return remote != null && remote.isEnabled();
    }
    
    public boolean isLocalEnabled() {
        return local != null && local.isEnabled();
    }
    
    public boolean isClientInterceptorEnabled(String interceptorClassName) {
        return remote != null && remote.isClientInterceptorEnabled(interceptorClassName);
    }
    
    @Override
    public void validateConfig() {
        assert minTextThreshold >= 0 : "Minimum text threshold must be non-negative";
        
        if (local != null) {
            local.validateConfig();
        }
        
        if (remote != null) {
            remote.validateConfig();
        }
        
        // Ensure at least one fallback is configured if minTextThreshold is set
        if (minTextThreshold > 0) {
            boolean hasAnyFallback = (local != null && local.isEnabled()) || 
                                    (remote != null && remote.isEnabled());
            if (!hasAnyFallback) {
                System.out.println("Warning: minTextThreshold is set but no fallback is enabled");
            }
        }
    }
}