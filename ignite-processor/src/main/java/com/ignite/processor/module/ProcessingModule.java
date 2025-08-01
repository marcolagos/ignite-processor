package com.ignite.processor.module;

import com.ignite.processor.interfaces.DatabaseService;
import com.ignite.processor.interfaces.FileParserService;
import com.ignite.processor.interfaces.JobProcessingService;
import com.ignite.processor.service.DatabaseServiceS3Impl;
import com.ignite.processor.service.FileParserServiceImpl;
import com.ignite.processor.service.JobProcessingServiceImpl;
import dagger.Binds;
import dagger.Module;

import javax.inject.Singleton;

@SuppressWarnings("unused")
@Module
public abstract class ProcessingModule {

    @Binds
    @Singleton
    abstract JobProcessingService bindJobProcessingService(JobProcessingServiceImpl impl);

    @Binds
    @Singleton
    abstract DatabaseService bindDatabaseService(DatabaseServiceS3Impl impl);

    @Binds
    @Singleton
    abstract FileParserService bindFileParserService(FileParserServiceImpl impl);
}

