package com.ignite.processor.module;

import com.ignite.processor.common.ShutdownGracePeriodProvider;
import com.ignite.processor.config.*;
import dagger.Module;
import dagger.Provides;

import javax.inject.Singleton;

@SuppressWarnings("unused")
@Module
public class ConfigModule {
    
    private final AppConfig appConfig;
    
    public ConfigModule(AppConfig appConfig) {
        this.appConfig = appConfig;
    }

    @Provides
    @Singleton
    public ShutdownGracePeriodProvider provideShutdownGracePeriodProvider() {
        return () -> appConfig.getServer().getGrpc().getShutdownGracePeriodSeconds();
    }

    @Provides
    @Singleton
    public FallbackConfig provideFallbackConfig() {
        return appConfig.getFallback();
    }

    @Provides
    @Singleton
    public JobConfig provideJobConfig() {
        return appConfig.getJob();
    }

    @Provides
    @Singleton
    public ParsersConfig provideParsersConfig() {
        return appConfig.getParsers();
    }

    @Provides
    @Singleton
    public ServerConfig provideServerConfig() {
        return appConfig.getServer();
    }

    @Provides
    @Singleton
    public ServicesConfig provideServicesConfig() {
        return appConfig.getServices();
    }
}
