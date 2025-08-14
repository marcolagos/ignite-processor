package com.ignite.processor.fallback;

import com.company.fulcrum.proto.common.JobRequest;
import com.ignite.processor.config.FallbackConfig;
import com.ignite.processor.interfaces.FileParser;
import com.ignite.processor.interfaces.FileProvider;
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
    private final FileProvider fileProvider;
    private final FileParser localParser;
    
    @Inject
    public LocalFallbackProxyImpl(
            FallbackConfig fallbackConfig,
            FileProvider fileProvider,
            @Named("fallback") FileParser localParser
    ) {
        this.fallbackConfig = fallbackConfig;
        this.fileProvider = fileProvider;
        this.localParser = localParser;
        
        if (fallbackConfig.isLocalEnabled() && localParser == null) {
            logger.warn("Local fallback is enabled but no local parser is available");
        }
    }
    
    @Override
    public String forward(JobRequest originalRequest) {
        if (!fallbackConfig.isLocalEnabled()) {
            logger.debug("Local fallback is disabled");
            return "";
        }
        
        if (localParser == null) {
            logger.error("Local fallback is enabled but parser is not available");
            throw new RuntimeException("Local fallback parser not configured");
        }
        
        try {
            logger.info("Processing job {} with local fallback parser", originalRequest.getJobId());

            // Download file data
            byte[] fileData = downloadFile(originalRequest);

            // Parse with local parser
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
    
    private byte[] downloadFile(JobRequest request) {
        try {
            // Create a simple Job wrapper for file download
            com.ignite.processor.common.Job job = new com.ignite.processor.common.Job(request);
            return fileProvider.download(job);
        } catch (Exception e) {
            logger.error("Failed to download file for local fallback: {}", e.getMessage());
            throw new RuntimeException("Failed to download file for local fallback", e);
        }
    }
    
    @Override
    public void shutdown() {
        logger.debug("LocalFallbackProxyImpl shutdown");
    }
}