package com.ignite.processor.module;

import com.ignite.processor.common.Job;
import com.ignite.processor.common.ExecutableTask;
import com.ignite.processor.interfaces.ResourceManagerService;
import com.ignite.processor.interfaces.Scheduler;
import com.ignite.processor.service.ResourceManagedScheduler;
import com.ignite.processor.service.ResourceManagerServiceImpl;
import dagger.Module;
import dagger.Provides;

import javax.inject.Singleton;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;

@SuppressWarnings("unused")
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
        return new ResourceManagerServiceImpl();
    }
}
