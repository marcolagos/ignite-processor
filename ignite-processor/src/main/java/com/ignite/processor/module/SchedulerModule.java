package com.ignite.processor.module;

import com.ignite.processor.common.Job;
import com.ignite.processor.common.ExecutableTask;
import com.ignite.processor.interfaces.ResourceManagerService;
import com.ignite.processor.interfaces.Scheduler;
import com.ignite.processor.service.ResourceManagedScheduler;
import com.ignite.processor.service.ResourceManagerServiceImpl;
import dagger.Binds;
import dagger.Module;
import dagger.Provides;

import javax.inject.Singleton;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

@Module
public abstract class SchedulerModule {

    @Binds
    @Singleton
    abstract Scheduler<Job> bindScheduler(ResourceManagedScheduler<Job> impl);

    @Provides
    @Singleton
    BlockingQueue<ExecutableTask<Job>> provideBlockingQueue() {
        return new LinkedBlockingQueue<>();
    }

    @Provides
    @Singleton
    ResourceManagerService provideResourceManagerService() {
        // TODO: Read from a configuration file
        long MAX_MEMORY = 1024;
        return new ResourceManagerServiceImpl(MAX_MEMORY);
    }
}

