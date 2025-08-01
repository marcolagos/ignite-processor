package com.ignite.processor;

import com.ignite.processor.module.*;
import dagger.Component;

import javax.inject.Singleton;

@SuppressWarnings("unused")
@Singleton
@Component(modules = {
        ConfigModule.class,
        ExecutorModule.class,
        ParserModule.class,
        SchedulerModule.class,
        ProcessingModule.class,
        GrpcServerModule.class,
        InterceptorModule.class,
        OrchestrationModule.class
})
public interface IgniteProcessingComponent {
    IgniteLifecycleManager getIgniteLifecycleManager();
    
    @Component.Builder
    interface Builder {
        Builder configModule(ConfigModule configModule);
        IgniteProcessingComponent build();
    }
}