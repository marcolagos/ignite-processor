package com.ignite.processor.fallback;

import com.company.fulcrum.proto.common.JobRequest;
import com.ignite.processor.config.FallbackConfig;
import com.ignite.processor.interfaces.FileParser;
import com.ignite.processor.interfaces.LocalFallbackProxy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.inject.Inject;
import javax.inject.Named;
import javax.inject.Singleton;

@Singleton
public class LocalFallbackProxyImpl implements LocalFallbackProxy {
    
    private static final Logger logger = LoggerFactory.getLogger(LocalFallbackProxyImpl.class);
    
    private final FallbackConfig fallbackConfig;
    private final FileParser localParser;
    
    @Inject
    public LocalFallbackProxyImpl(
            FallbackConfig fallbackConfig,
            @Named("fallback") FileParser localParser
    ) {
        this.fallbackConfig = fallbackConfig;
        this.localParser = localParser;
        
        if (fallbackConfig.isLocalEnabled() && localParser == null) {
            logger.warn("Local fallback is enabled but no local parser is available");
        }
    }
    
    @Override
    public String forward(JobRequest originalRequest, byte[] fileData) {
        if (!fallbackConfig.isLocalEnabled()) {
            logger.debug("Local fallback is disabled");
            return "";
        }
        
        if (localParser == null) {
            logger.error("Local fallback is enabled but parser is not available");
            throw new RuntimeException("Local fallback parser not configured");
        }
        
        if (fileData == null || fileData.length == 0) {
            logger.error("No file data provided for local fallback");
            throw new IllegalArgumentException("File data is required for local fallback");
        }
        
        try {
            logger.info("Processing job {} with local fallback parser", originalRequest.getJobId());

            String extractedText = localParser.parse(fileData);
            
            logger.info("Local fallback successful for job {}, extracted {} characters",
                       originalRequest.getJobId(), extractedText.length());
            
            return extractedText;
            
        } catch (Exception e) {
            logger.error("Local fallback failed for job {}: {}", 
                        originalRequest.getJobId(), e.getMessage(), e);
            throw new RuntimeException("Local fallback processing failed", e);
        }
    }
    
    @Override
    public void shutdown() {
        logger.debug("LocalFallbackProxyImpl shutdown");
    }
}