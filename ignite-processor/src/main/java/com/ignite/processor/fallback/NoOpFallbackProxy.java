package com.ignite.processor.fallback;

import com.company.denarro.proto.common.JobRequest;
import com.ignite.processor.interfaces.LocalFallbackProxy;
import com.ignite.processor.interfaces.RemoteFallbackProxy;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class NoOpFallbackProxy implements RemoteFallbackProxy, LocalFallbackProxy {
    
    private static final Logger logger = LoggerFactory.getLogger(NoOpFallbackProxy.class);
    
    @Inject
    public NoOpFallbackProxy() {
        logger.info("NoOp fallback proxy initialized (fallback disabled)");
    }
    
    @Override
    public String forward(JobRequest originalRequest, byte[] fileData) {
        logger.debug("NoOp local fallback - returning empty text for job {}", originalRequest.getJobId());
        return "";
    }
    
    @Override
    public String forward(JobRequest originalRequest) {
        logger.debug("NoOp remote fallback - returning empty text for job {}", originalRequest.getJobId());
        return "";
    }
    
    @Override
    public void shutdown() {
        logger.debug("NoOp fallback proxy - shutdown called (no-op)");
    }
}