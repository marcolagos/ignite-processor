package com.ignite.processor.module;

import com.ignite.processor.grpc.GrpcServerControllerImpl;
import com.ignite.processor.grpc.JobGrpcService;
import com.ignite.processor.interfaces.GrpcServerController;
import dagger.Binds;
import dagger.Module;
import dagger.Provides;
import io.grpc.BindableService;

import javax.inject.Singleton;
import java.util.List;

@Module
public abstract class GrpcServerModule {
    @Binds
    @Singleton
    abstract GrpcServerController bindGrpcServerManager(GrpcServerControllerImpl impl);

    @Provides
    @Singleton
    static List<BindableService> provideGrpcServices(JobGrpcService jobGrpcService) {
        return List.of(jobGrpcService);
    }
}