package com.ignite.processor.module;

import com.ignite.processor.config.AppConfig;
import com.ignite.processor.grpc.GrpcServerControllerImpl;
import com.ignite.processor.grpc.JobGrpcService;
import com.ignite.processor.interfaces.GrpcServerController;
import dagger.Binds;
import dagger.Module;
import dagger.Provides;
import io.grpc.BindableService;

import javax.inject.Singleton;
import java.util.List;
import java.util.stream.Stream;

@SuppressWarnings("unused")
@Module
public abstract class ServerModule {
    @Binds
    @Singleton
    abstract GrpcServerController bindGrpcServerManager(GrpcServerControllerImpl impl);

    @Provides
    @Singleton
    static List<BindableService> provideGrpcServices(AppConfig appConfig, JobGrpcService jobGrpcService) {
        return Stream.<BindableService>of(
            jobGrpcService
        )
        .filter(service -> appConfig.getServices().isServiceEnabled(
            service.getClass().getSimpleName()
        ))
        .toList();
    }
}