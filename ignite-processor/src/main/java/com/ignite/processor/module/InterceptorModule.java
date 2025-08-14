package com.ignite.processor.module;

import com.ignite.processor.config.FallbackConfig;
import com.ignite.processor.config.ServerConfig;
import com.ignite.processor.interceptor.GrpcExceptionInterceptor;
import com.ignite.processor.interceptor.LoggingInterceptor;
import com.ignite.processor.interceptor.TracingClientInterceptor;
import com.ignite.processor.interceptor.TracingInterceptor;
import dagger.Module;
import dagger.Provides;
import io.grpc.ClientInterceptor;
import io.grpc.ServerInterceptor;

import javax.inject.Singleton;
import java.util.List;
import java.util.stream.Stream;

@SuppressWarnings("unused")
@Module
public class InterceptorModule {

    @Provides
    @Singleton
    static ServerInterceptor provideGrpcExceptionInterceptor() {
        return new GrpcExceptionInterceptor();
    }

    @Provides
    @Singleton
    static ServerInterceptor provideLoggingInterceptor() {
        return new LoggingInterceptor();
    }

    @Provides
    @Singleton
    static ServerInterceptor provideTracingInterceptor() {
        return new TracingInterceptor();
    }

    @Provides
    @Singleton
    static ClientInterceptor provideTracingClientInterceptor() {
        return new TracingClientInterceptor();
    }

    @Provides
    @Singleton
    static List<ServerInterceptor> provideServerInterceptors(
            ServerConfig serverConfig,
            GrpcExceptionInterceptor grpcExceptionInterceptor,
            LoggingInterceptor loggingInterceptor,
            TracingInterceptor tracingInterceptor) {

        return Stream.of(
            tracingInterceptor,
            loggingInterceptor,
            grpcExceptionInterceptor
        )
        .filter(interceptor -> serverConfig.isInterceptorEnabled(
            interceptor.getClass().getSimpleName()
        ))
        .toList();
    }

    @Provides
    @Singleton
    static List<ClientInterceptor> provideClientInterceptors(FallbackConfig fallbackConfig, TracingClientInterceptor tracingClientInterceptor) {
        if (!fallbackConfig.isRemoteEnabled() || 
            fallbackConfig.getRemote() == null || 
            fallbackConfig.getRemote().getClient() == null) {
            return List.of();
        }
        
        return Stream.<ClientInterceptor>of(
            tracingClientInterceptor
        )
        .filter(interceptor -> fallbackConfig.isClientInterceptorEnabled(
            interceptor.getClass().getSimpleName()
        ))
        .toList();
    }
}

