package com.ignite.processor.module;

import com.ignite.processor.config.FallbackConfig;
import com.ignite.processor.fallback.FallbackProxy;
import com.ignite.processor.fallback.GrpcFallbackProxy;
import com.ignite.processor.fallback.NoOpFallbackProxy;
import com.ignite.processor.fallback.OcrJobRequestBuilder;
import dagger.Module;
import dagger.Provides;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.annotation.Nullable;
import javax.inject.Singleton;
import java.util.Map;
import java.util.HashMap;

@SuppressWarnings("unused")
@Module
public class FallbackModule {
    
    private static final Logger logger = LoggerFactory.getLogger(FallbackModule.class);
    
    @Provides
    @Singleton
    static Map<String, GrpcFallbackProxy.JobRequestBuilder> provideJobRequestBuilders(
            OcrJobRequestBuilder ocrJobRequestBuilder) {
        Map<String, GrpcFallbackProxy.JobRequestBuilder> builders = new HashMap<>();
        builders.put(ocrJobRequestBuilder.getClass().getSimpleName().toLowerCase(), ocrJobRequestBuilder);
        return builders;
    }
    
    @Provides
    @Singleton
    @Nullable
    static GrpcFallbackProxy.JobRequestBuilder provideJobRequestBuilder(
            FallbackConfig fallbackConfig,
            Map<String, GrpcFallbackProxy.JobRequestBuilder> builders) {

        if (!fallbackConfig.isEnabled()) {
            logger.debug("Fallback is disabled, returning null JobRequestBuilder");
            return null;
        }

        String builderName = fallbackConfig.getBuilder();
        GrpcFallbackProxy.JobRequestBuilder builder = builders.get(builderName);
        
        if (builder == null) {
            logger.error("Request builder '{}' not found, available builders: {}",
                    builderName, builders.keySet());
            throw new IllegalStateException("Request builder not found: " + builderName);
        }
        logger.info("gRPC client using request builder: {}", builder.getClass().getSimpleName());
        return builder;
    }
    
    @Provides
    @Singleton
    static FallbackProxy provideFallbackProxy(
            FallbackConfig fallbackConfig,
            GrpcFallbackProxy grpcFallbackProxy,
            NoOpFallbackProxy noOpFallbackProxy) {
        
        if (fallbackConfig.isEnabled()) {
            logger.info("Fallback is enabled, using GrpcFallbackProxy");
            return grpcFallbackProxy;
        } else {
            logger.info("Fallback is disabled, using NoOpFallbackProxy");
            return noOpFallbackProxy;
        }
    }
}