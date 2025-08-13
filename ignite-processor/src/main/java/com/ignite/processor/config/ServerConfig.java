package com.ignite.processor.config;

import lombok.Getter;
import lombok.Setter;

import java.util.Map;

import static com.ignite.processor.common.ConfigUtils.transformKeys;
import static com.ignite.processor.common.Constants.SERVER_INTERCEPTOR_SUFFIX;

@Getter
@Setter
public class ServerConfig implements BaseConfig {
    
    private Grpc grpc;
    private Map<String, Boolean> interceptors;
    
    @Getter
    @Setter
    public static class Grpc {
        private int maxMessageSizeMb;
        private int keepaliveSeconds;
        private int keepaliveTimeoutSeconds;
        private boolean keepaliveWithoutCalls;
        private int handshakeTimeoutSeconds;
        private int shutdownGracePeriodSeconds;
    }
    
    public void normalizeKeys() {
        interceptors = transformKeys(interceptors, SERVER_INTERCEPTOR_SUFFIX);
    }
    
    public boolean isInterceptorEnabled(String interceptorClassName) {
        return interceptors != null && 
               interceptors.getOrDefault(interceptorClassName.toLowerCase(), false);
    }
    
    @Override
    public void validateConfig() {
        assert grpc != null : "gRPC configuration is required";
        assert grpc.getMaxMessageSizeMb() > 0 : "Maximum message size must be positive";
        assert grpc.getKeepaliveSeconds() > 0 : "Keep-alive seconds must be positive";
        assert grpc.getKeepaliveTimeoutSeconds() > 0 : "Keep-alive timeout must be positive";
        assert grpc.getHandshakeTimeoutSeconds() > 0 : "Handshake timeout must be positive";
        assert grpc.getShutdownGracePeriodSeconds() >= 0 : "Shutdown grace period must be non-negative";
    }
}