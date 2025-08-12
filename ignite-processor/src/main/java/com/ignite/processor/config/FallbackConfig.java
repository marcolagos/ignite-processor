package com.ignite.processor.config;

import lombok.Getter;
import lombok.Setter;

import java.util.Map;

import static com.ignite.processor.common.ConfigUtils.transformKeys;
import static com.ignite.processor.common.Constants.CLIENT_INTERCEPTOR_SUFFIX;

@Getter
@Setter
public class FallbackConfig {
    
    private boolean enabled;
    private int minTextThreshold;
    private String parser;
    private Client client;
    
    @Getter
    @Setter
    public static class Client {
        private Grpc grpc;
        
        @Getter
        @Setter
        public static class Grpc {
            private String endpoint;
            private int timeoutSeconds;
            private Map<String, Boolean> interceptors;
            
            public void normalizeKeys() {
                interceptors = transformKeys(interceptors, CLIENT_INTERCEPTOR_SUFFIX);
            }
            
            public boolean isInterceptorEnabled(String interceptorClassName) {
                return interceptors != null && 
                       interceptors.getOrDefault(interceptorClassName.toLowerCase(), false);
            }
        }
        
        public void normalizeKeys() {
            if (grpc != null) {
                grpc.normalizeKeys();
            }
        }
        
        public boolean isInterceptorEnabled(String interceptorClassName) {
            return grpc != null && grpc.isInterceptorEnabled(interceptorClassName);
        }
    }
    
    public void normalizeKeys() {
        if (client != null) {
            client.normalizeKeys();
        }
    }
    
    public boolean isClientInterceptorEnabled(String interceptorClassName) {
        return client != null && client.isInterceptorEnabled(interceptorClassName);
    }
}