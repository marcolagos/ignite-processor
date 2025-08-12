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
    public AppConfig provideAppConfig() {
        return appConfig;
    }

    @Provides
    @Singleton
    public ShutdownGracePeriodProvider provideShutdownGracePeriodProvider() {
        return () -> appConfig.getServer().getGrpc().getShutdownGracePeriodSeconds();
    }
}
