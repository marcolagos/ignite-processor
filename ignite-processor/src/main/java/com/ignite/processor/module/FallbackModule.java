package com.ignite.processor.module;

import com.ignite.processor.config.FallbackConfig;
import com.ignite.processor.config.ParsersConfig;
import com.ignite.processor.fallback.*;
import com.ignite.processor.interfaces.FileParser;
import com.ignite.processor.interfaces.LocalFallbackProxy;
import com.ignite.processor.interfaces.RemoteFallbackProxy;
import com.ignite.processor.parser.*;
import dagger.Module;
import dagger.Provides;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.annotation.Nullable;
import javax.inject.Named;
import javax.inject.Singleton;
import java.util.Map;
import java.util.HashMap;
import java.util.stream.Stream;

@SuppressWarnings("unused")
@Module
public class FallbackModule {
    
    private static final Logger logger = LoggerFactory.getLogger(FallbackModule.class);
    
    @Provides
    @Singleton
    static Map<String, RemoteFallbackProxyImpl.JobRequestBuilder> provideJobRequestBuilders(
            OcrJobRequestBuilder ocrJobRequestBuilder) {
        Map<String, RemoteFallbackProxyImpl.JobRequestBuilder> builders = new HashMap<>();
        builders.put(ocrJobRequestBuilder.getClass().getSimpleName().toLowerCase(), ocrJobRequestBuilder);
        return builders;
    }
    
    @Provides
    @Singleton
    @Nullable
    static RemoteFallbackProxyImpl.JobRequestBuilder provideJobRequestBuilder(
            FallbackConfig fallbackConfig,
            Map<String, RemoteFallbackProxyImpl.JobRequestBuilder> builders) {

        if (!fallbackConfig.isRemoteEnabled()) {
            logger.debug("Remote fallback is disabled, returning null JobRequestBuilder");
            return null;
        }
        
        String builderName = fallbackConfig.getRemote() != null ? fallbackConfig.getRemote().getBuilder() : null;
        RemoteFallbackProxyImpl.JobRequestBuilder builder = builders.get(builderName);
        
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
    @Named("fallback")
    static FileParser provideLocalFallbackParser(
            ParsersConfig parsersConfig,
            FallbackConfig fallbackConfig,
            OcrFileParser ocrFileParser,
            LlamaFileParser llamaFileParser,
            NoOpFileParser noOpFileParser
    ) {
        if (!fallbackConfig.isLocalEnabled()) {
            return noOpFileParser;
        }

        return Stream.of(ocrFileParser, llamaFileParser)
                .filter(parser -> parsersConfig.isParserEnabled(parser.getClass().getSimpleName()))
                .filter(parser -> parser.getClass().getSimpleName()
                        .equals(fallbackConfig.getLocal().getParser()))
                .findFirst()
                .orElse(noOpFileParser);
    }

    @Provides
    @Singleton
    static LocalFallbackProxy provideLocalFallbackProxy(
            FallbackConfig fallbackConfig,
            LocalFallbackProxyImpl localFallbackProxyImpl,
            NoOpFallbackProxy noOpFallbackProxy
    ) {
        if (fallbackConfig.isLocalEnabled() && localFallbackProxyImpl != null) {
            logger.info("Using LocalFallbackProxyImpl for LocalFallbackProxy interface");
            return localFallbackProxyImpl;
        } else {
            logger.info("No local fallback enabled, using NoOpFallbackProxy");
            return noOpFallbackProxy;
        }
    }
    
    @Provides
    @Singleton
    static RemoteFallbackProxy provideRemoteFallbackProxy(
            FallbackConfig fallbackConfig,
            RemoteFallbackProxyImpl remoteFallbackProxyImpl,
            NoOpFallbackProxy noOpFallbackProxy
    ) {
        if (fallbackConfig.isRemoteEnabled() && remoteFallbackProxyImpl != null) {
            logger.info("Using RemoteFallbackProxyImpl for RemoteFallbackProxy interface");
            return remoteFallbackProxyImpl;
        } else {
            logger.info("No remote fallback enabled, using NoOpFallbackProxy");
            return noOpFallbackProxy;
        }
    }
}