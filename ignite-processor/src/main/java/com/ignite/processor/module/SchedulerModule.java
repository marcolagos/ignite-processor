package com.ignite.processor.module;

import com.ignite.processor.common.Job;
import com.ignite.processor.common.ExecutableTask;
import com.ignite.processor.interfaces.ResourceManagerService;
import com.ignite.processor.service.ResourceManagerServiceImpl;
import dagger.Module;
import dagger.Provides;

import javax.inject.Singleton;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

@Module
public class SchedulerModule {

    @Provides
    @Singleton
    BlockingQueue<ExecutableTask<Job>> provideBlockingQueue() {
        return new LinkedBlockingQueue<>();
    }

    @Provides
    @Singleton
    ResourceManagerService provideResourceManagerService() {
        long MAX_MEMORY = 1024;
        return new ResourceManagerServiceImpl(MAX_MEMORY);
    }
}

