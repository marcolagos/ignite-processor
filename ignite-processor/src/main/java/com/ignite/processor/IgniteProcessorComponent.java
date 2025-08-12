package com.ignite.processor;

import com.ignite.processor.module.*;
import dagger.Component;

import javax.inject.Singleton;

@SuppressWarnings("unused")
@Singleton
@Component(modules = {
        ConfigModule.class,
        ExecutorModule.class,
        FallbackModule.class,
        InterceptorModule.class,
        OrchestrationModule.class,
        ProcessingModule.class,
        ServerModule.class,
})
public interface IgniteProcessorComponent {
    IgniteLifecycleManager getIgniteLifecycleManager();
    
    @Component.Builder
    interface Builder {
        Builder configModule(ConfigModule configModule);
        IgniteProcessorComponent build();
    }
}