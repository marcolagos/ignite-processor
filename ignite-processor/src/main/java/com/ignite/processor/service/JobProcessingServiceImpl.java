package com.ignite.processor.service;

import com.ignite.processor.IgniteLifecycleManager;
import com.ignite.processor.common.Job;
import com.ignite.processor.config.FallbackConfig;
import com.ignite.processor.fallback.GrpcFallbackProxy;
import com.ignite.processor.interfaces.FileProvider;
import com.ignite.processor.interfaces.FileParserService;
import com.ignite.processor.interfaces.JobProcessingService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.inject.Inject;
import javax.inject.Provider;
import javax.inject.Singleton;
import java.util.concurrent.CompletionException;

@Singleton
public class JobProcessingServiceImpl implements JobProcessingService {

    private static final Logger logger = LoggerFactory.getLogger(JobProcessingServiceImpl.class);

    private final FileProvider fileProvider;
    private final FileParserService fileParserService;
    private final FallbackConfig fallbackConfig;
    private final Provider<GrpcFallbackProxy> grpcFallbackProxyProvider;
    private final IgniteLifecycleManager lifecycleManager;
    private boolean fallbackProxyInitialized = false;

    @Inject
    public JobProcessingServiceImpl(
            FileProvider fileProvider,
            FileParserService fileParserService,
            FallbackConfig fallbackConfig,
            Provider<GrpcFallbackProxy> grpcFallbackProxyProvider,
            IgniteLifecycleManager lifecycleManager) {
        this.fileProvider = fileProvider;
        this.fileParserService = fileParserService;
        this.fallbackConfig = fallbackConfig;
        this.grpcFallbackProxyProvider = grpcFallbackProxyProvider;
        this.lifecycleManager = lifecycleManager;
    }

    @Override
    public void processJob(Job job) throws InterruptedException {
        job.startTimer();
        byte[] fileData = fileProvider.download(job);

        try {
            String extractedText = fileParserService.parseFile(job.getJobRequest().getFileType(), fileData).join();
            job.setText(extractedText);

            if (shouldUseFallback(job)) {
                logger.info("Text extraction below threshold ({} chars < {}), calling fallback",
                        job.getText().length(), fallbackConfig.getMinTextThreshold());

                try {
                    GrpcFallbackProxy fallbackProxy = grpcFallbackProxyProvider.get();
                    if (!fallbackProxyInitialized) {
                        lifecycleManager.setGrpcFallbackProxy(fallbackProxy);
                        fallbackProxyInitialized = true;
                    }
                    String fallbackText = fallbackProxy.forward(job.getJobRequest());
                    job.setText(fallbackText);
                    logger.info("Fallback successful, new text length: {}", fallbackText.length());
                } catch (Exception e) {
                    logger.error("Fallback failed, keeping original text", e);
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
        if (!fallbackConfig.isEnabled()) {
            return false;
        }
        String text = job.getText();
        return (text == null || text.trim().isEmpty() || text.length() < fallbackConfig.getMinTextThreshold());
    }
}