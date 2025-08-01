package com.ignite.processor.config;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class GrpcConfig {

    private ServerConfig server;

    @Getter
    @Setter
    public static class ServerConfig {
        private int port;
        private int maxMessageSize;
        private int shutdownGracePeriod;
        private int keepalive;
        private int keepaliveTimeout;
        private boolean keepaliveWithoutCalls;
        private int handshakeTimeout;
    }
}
