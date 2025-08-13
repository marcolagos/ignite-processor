package com.ignite.processor.fallback;

import com.company.fulcrum.proto.common.JobRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class NoOpFallbackProxy implements FallbackProxy {
    
    private static final Logger logger = LoggerFactory.getLogger(NoOpFallbackProxy.class);
    
    @Inject
    public NoOpFallbackProxy() {
        logger.info("NoOp fallback proxy initialized (fallback disabled)");
    }
    
    @Override
    public String forward(JobRequest originalRequest) {
        logger.debug("NoOp fallback proxy - returning empty text for job {}", originalRequest.getJobId());
        return "";
    }
    
    @Override
    public void shutdown() {
        logger.debug("NoOp fallback proxy - shutdown called (no-op)");
    }
}