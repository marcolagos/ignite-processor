package com.fulcrum.parser.config;

import com.fulcrum.parser.interceptor.LoggingInterceptor;
import com.fulcrum.parser.interceptor.TracingInterceptor;
import net.devh.boot.grpc.server.interceptor.GrpcGlobalServerInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GrpcInterceptorConfig {

    @Bean
    @GrpcGlobalServerInterceptor
    TracingInterceptor tracingInterceptor() {
        return new TracingInterceptor();
    }

    @Bean
    @GrpcGlobalServerInterceptor
    LoggingInterceptor loggerInterceptor() {
        return new LoggingInterceptor();
    }
}
