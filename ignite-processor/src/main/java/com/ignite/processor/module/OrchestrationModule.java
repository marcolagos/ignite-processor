package com.ignite.processor.module;

import com.ignite.processor.interfaces.JobLifecycleService;
import com.ignite.processor.interfaces.JobOrchestrationService;
import com.ignite.processor.service.JobLifecycleServiceImpl;
import com.ignite.processor.service.JobOrchestrationServiceImpl;
import dagger.Binds;
import dagger.Module;

import javax.inject.Singleton;

@SuppressWarnings("unused")
@Module
public abstract class OrchestrationModule {

    @Binds
    @Singleton
    abstract JobOrchestrationService bindJobOrchestrationService(JobOrchestrationServiceImpl impl);

    // TODO: implement job lifecycle
    @Binds
    @Singleton
    abstract JobLifecycleService bindJobLifecycleService(JobLifecycleServiceImpl impl);
}
