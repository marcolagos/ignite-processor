package com.ignite.processor.module;

import com.ignite.processor.qualifier.CpuExecutor;
import com.ignite.processor.qualifier.IoExecutor;
import dagger.Module;
import dagger.Provides;

import javax.inject.Singleton;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

@SuppressWarnings("unused")
@Module
public class ExecutorModule {

    @Provides
    @Singleton
    @IoExecutor
    ExecutorService provideIoExecutor() {
        // Virtual threads for IO-bound tasks
        return Executors.newVirtualThreadPerTaskExecutor();
    }

    @Provides
    @Singleton
    @CpuExecutor
    ExecutorService provideCpuExecutor() {
        // Fixed pool for CPU-heavy parsing
        int cores = Runtime.getRuntime().availableProcessors();
        return Executors.newFixedThreadPool(cores);
    }
}

