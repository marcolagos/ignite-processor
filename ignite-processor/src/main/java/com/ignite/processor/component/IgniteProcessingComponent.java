package com.ignite.processor.component;

import com.ignite.processor.interfaces.GrpcServerController;
import com.ignite.processor.interfaces.JobOrchestrationService;
import com.ignite.processor.module.*;
import dagger.Component;

import javax.inject.Singleton;

@Singleton
@Component(modules = {
        ExecutorModule.class,
        ParserModule.class,
        SchedulerModule.class,
        ProcessingModule.class,
        GrpcServerModule.class,
        InterceptorModule.class
})
public interface IgniteProcessingComponent {
    JobOrchestrationService getJobOrchestrationService();
    GrpcServerController getGrpcServerManager();
}