package com.ignite.processor.module;

import com.ignite.processor.config.FallbackConfig;
import com.ignite.processor.config.ParsersConfig;
import com.ignite.processor.fallback.FallbackProxy;
import com.ignite.processor.fallback.GrpcFallbackProxy;
import com.ignite.processor.fallback.LocalFallbackProxy;
import com.ignite.processor.fallback.NoOpFallbackProxy;
import com.ignite.processor.fallback.OcrJobRequestBuilder;
import com.ignite.processor.interfaces.FileParser;
import com.ignite.processor.parser.LlamaFileParser;
import dagger.Module;
import dagger.Provides;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.annotation.Nullable;
import javax.inject.Named;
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

        if (!fallbackConfig.isRemoteEnabled()) {
            logger.debug("Remote fallback is disabled, returning null JobRequestBuilder");
            return null;
        }
        
        // Get builder from remote config
        String builderName = fallbackConfig.getRemote() != null ? 
                            fallbackConfig.getRemote().getBuilder() : null;
        
        if (builderName == null) {
            logger.error("Remote fallback is enabled but no builder specified");
            throw new IllegalStateException("Remote fallback builder not configured");
        }
        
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
    @Named("llama")
    @Nullable
    static FileParser provideLlamaParser(
            ParsersConfig parsersConfig,
            LlamaFileParser llamaFileParser) {
        
        if (parsersConfig.isParserEnabled("LlamaFileParser")) {
            logger.info("Llama parser is enabled");
            return llamaFileParser;
        } else {
            logger.debug("Llama parser is disabled");
            return null;
        }
    }
    
    @Provides
    @Singleton
    @Nullable
    static LocalFallbackProxy provideLocalFallbackProxy(
            FallbackConfig fallbackConfig,
            LocalFallbackProxy localFallbackProxy) {
        
        if (fallbackConfig.isLocalEnabled()) {
            logger.info("Local fallback is enabled, providing LocalFallbackProxy");
            return localFallbackProxy;
        } else {
            logger.debug("Local fallback is disabled, returning null");
            return null;
        }
    }
    
    @Provides
    @Singleton
    @Nullable
    static GrpcFallbackProxy provideGrpcFallbackProxy(
            FallbackConfig fallbackConfig,
            GrpcFallbackProxy grpcFallbackProxy) {
        
        if (fallbackConfig.isRemoteEnabled()) {
            logger.info("Remote fallback is enabled, providing GrpcFallbackProxy");
            return grpcFallbackProxy;
        } else {
            logger.debug("Remote fallback is disabled, returning null");
            return null;
        }
    }
    
    // Legacy FallbackProxy binding for backward compatibility
    @Provides
    @Singleton
    static FallbackProxy provideFallbackProxy(
            FallbackConfig fallbackConfig,
            @Nullable GrpcFallbackProxy grpcFallbackProxy,
            @Nullable LocalFallbackProxy localFallbackProxy,
            NoOpFallbackProxy noOpFallbackProxy) {
        
        // Prefer remote fallback for backward compatibility
        if (fallbackConfig.isRemoteEnabled() && grpcFallbackProxy != null) {
            logger.info("Using GrpcFallbackProxy for FallbackProxy interface");
            return grpcFallbackProxy;
        } else if (fallbackConfig.isLocalEnabled() && localFallbackProxy != null) {
            logger.info("Using LocalFallbackProxy for FallbackProxy interface");
            return localFallbackProxy;
        } else {
            logger.info("No fallback enabled, using NoOpFallbackProxy");
            return noOpFallbackProxy;
        }
    }
}