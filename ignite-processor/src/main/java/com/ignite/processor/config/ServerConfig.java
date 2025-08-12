package com.ignite.processor.config;

import lombok.Getter;
import lombok.Setter;

import java.util.Map;

import static com.ignite.processor.common.ConfigUtils.transformKeys;
import static com.ignite.processor.common.Constants.SERVER_INTERCEPTOR_SUFFIX;

@Getter
@Setter
public class ServerConfig {
    
    private Grpc grpc;
    private Map<String, Boolean> interceptors;
    
    @Getter
    @Setter
    public static class Grpc {
        private int port;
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
}