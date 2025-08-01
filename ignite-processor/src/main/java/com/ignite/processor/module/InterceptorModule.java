package com.ignite.processor.module;

import com.ignite.processor.config.AppConfig;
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
            AppConfig appConfig,
            GrpcExceptionInterceptor grpcExceptionInterceptor,
            LoggingInterceptor loggingInterceptor,
            TracingInterceptor tracingInterceptor) {

        return Stream.of(
            tracingInterceptor,
            loggingInterceptor,
            grpcExceptionInterceptor
        )
        .filter(interceptor -> appConfig.getFeatures().isInterceptorEnabled(
            "server",
            interceptor.getClass().getSimpleName()
        ))
        .toList();
    }

    @Provides
    @Singleton
    static List<ClientInterceptor> provideClientInterceptors(AppConfig appConfig, TracingClientInterceptor tracingClientInterceptor) {
        return Stream.<ClientInterceptor>of(
            tracingClientInterceptor
        )
        .filter(interceptor -> appConfig.getFeatures().isInterceptorEnabled(
            "client",
            interceptor.getClass().getSimpleName()
        ))
        .toList();
    }
}

