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

    @Binds
    @Singleton
    abstract BlockingQueue<ExecutableTask<Job>> provideBlockingQueue(LinkedBlockingQueue<ExecutableTask<Job>> impl);

    @Provides
    @Singleton
    static ResourceManagerService provideResourceManagerService() {
        long MAX_MEMORY = 1024; // TODO: Read from config file
        return new ResourceManagerServiceImpl(MAX_MEMORY);
    }
}
