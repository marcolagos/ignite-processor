package com.ignite.processor.module;

import ch.qos.logback.core.net.server.Client;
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
            GrpcExceptionInterceptor grpcExceptionInterceptor,
            LoggingInterceptor loggingInterceptor,
            TracingInterceptor tracingInterceptor) {
        return List.of(
                tracingInterceptor,
                loggingInterceptor,
                grpcExceptionInterceptor
        );
    }

    @Provides
    @Singleton
    static List<ClientInterceptor> provideClientInterceptors(TracingClientInterceptor tracingClientInterceptor) {
        return List.of(tracingClientInterceptor);
    }
}

