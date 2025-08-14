package com.ignite.processor.service;

import com.ignite.processor.common.Job;
import com.ignite.processor.config.FallbackConfig;
import com.ignite.processor.fallback.FallbackProxy;
import com.ignite.processor.fallback.LocalFallbackProxy;
import com.ignite.processor.fallback.GrpcFallbackProxy;
import com.ignite.processor.interfaces.FileProvider;
import com.ignite.processor.interfaces.FileParserService;
import com.ignite.processor.interfaces.JobProcessingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.inject.Inject;
import javax.inject.Singleton;
import javax.annotation.Nullable;
import java.util.concurrent.CompletionException;

@Singleton
public class JobProcessingServiceImpl implements JobProcessingService {

    private static final Logger logger = LoggerFactory.getLogger(JobProcessingServiceImpl.class);

    private final FileProvider fileProvider;
    private final FileParserService fileParserService;
    private final FallbackConfig fallbackConfig;
    private final LocalFallbackProxy localFallbackProxy;
    private final GrpcFallbackProxy remoteFallbackProxy;

    @Inject
    public JobProcessingServiceImpl(
            FileProvider fileProvider,
            FileParserService fileParserService,
            FallbackConfig fallbackConfig,
            @Nullable LocalFallbackProxy localFallbackProxy,
            @Nullable GrpcFallbackProxy remoteFallbackProxy) {
        this.fileProvider = fileProvider;
        this.fileParserService = fileParserService;
        this.fallbackConfig = fallbackConfig;
        this.localFallbackProxy = localFallbackProxy;
        this.remoteFallbackProxy = remoteFallbackProxy;
    }

    @Override
    public void processJob(Job job) throws InterruptedException {
        job.startTimer();
        byte[] fileData = fileProvider.download(job);

        try {
            String extractedText = fileParserService.parseFile(job.getJobRequest().getFileType(), fileData).join();
            job.setText(extractedText);

            if (shouldUseFallback(job)) {
                logger.info("Text extraction below threshold ({} chars < {}), trying fallbacks",
                        job.getText().length(), fallbackConfig.getMinTextThreshold());

                if (fallbackConfig.isLocalEnabled() && localFallbackProxy != null) {
                    try {
                        logger.debug("Attempting local fallback for job {}", job.getJobRequest().getJobId());
                        String localText = localFallbackProxy.forward(job.getJobRequest());
                        if (!localText.isEmpty() && localText.length() > job.getText().length()) {
                            job.setText(localText);
                            logger.info("Local fallback successful, new text length: {}", localText.length());
                            
                            if (!shouldUseFallback(job)) {
                                return;
                            }
                        } else {
                            logger.debug("Local fallback returned insufficient text");
                        }
                    } catch (Exception e) {
                        logger.error("Local fallback failed for job {}", job.getJobRequest().getJobId(), e);
                    }
                }
                
                if (shouldUseFallback(job) && fallbackConfig.isRemoteEnabled() && remoteFallbackProxy != null) {
                    try {
                        logger.debug("Attempting remote fallback for job {}", job.getJobRequest().getJobId());
                        String remoteText = remoteFallbackProxy.forward(job.getJobRequest());
                        if (!remoteText.isEmpty() && remoteText.length() > job.getText().length()) {
                            job.setText(remoteText);
                            logger.info("Remote fallback successful, new text length: {}", remoteText.length());
                        } else {
                            logger.debug("Remote fallback returned insufficient text");
                        }
                    } catch (Exception e) {
                        logger.error("Remote fallback failed for job {}, keeping best available text", 
                                    job.getJobRequest().getJobId(), e);
                    }
                }
            }

        } catch (CompletionException e) {
            job.setJobStatus(false);
            throw new RuntimeException("Parsing failed", e.getCause());
        } finally {
            job.stopTimer();
        }
    }

    private boolean shouldUseFallback(Job job) {
        if (!fallbackConfig.isLocalEnabled() && !fallbackConfig.isRemoteEnabled()) {
            return false;
        }
        String text = job.getText();
        return (text == null || text.trim().isEmpty() || text.length() < fallbackConfig.getMinTextThreshold());
    }
}