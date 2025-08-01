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

import dagger.Module;
import dagger.Provides;

import javax.inject.Singleton;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

@Module
public class SchedulerModule {

    @Provides
    @Singleton
    static Scheduler<Job> provideScheduler(ResourceManagedScheduler<Job> scheduler) {
        return scheduler;
    }

    @Provides
    @Singleton
    static BlockingQueue<ExecutableTask<Job>> provideBlockingQueue() {
        return new LinkedBlockingQueue<>();
    }

    @Provides
    @Singleton
    static ResourceManagerService provideResourceManagerService() {
        long MAX_MEMORY = 1024; // TODO: Read from config file
        return new ResourceManagerServiceImpl(MAX_MEMORY);
    }
}
