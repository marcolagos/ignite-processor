package com.ignite.processor;

import com.ignite.processor.common.ShutdownGracePeriodProvider;
import com.ignite.processor.config.FallbackConfig;
import com.ignite.processor.fallback.GrpcFallbackProxy;
import com.ignite.processor.interfaces.GrpcServerController;
import com.ignite.processor.interfaces.JobOrchestrationService;
import com.ignite.processor.qualifier.CpuExecutor;
import com.ignite.processor.qualifier.IoExecutor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.inject.Inject;
import javax.inject.Provider;
import javax.inject.Singleton;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.TimeUnit;

@Singleton
public class IgniteLifecycleManager {

    private static final Logger logger = LoggerFactory.getLogger(IgniteLifecycleManager.class);

    private final JobOrchestrationService jobOrchestrationService;
    private final GrpcServerController grpcServerController;
    private final ExecutorService ioExecutor;
    private final ExecutorService cpuExecutor;
    private final int shutdownGracePeriod;
    private final Provider<GrpcFallbackProxy> grpcFallbackProxyProvider;
    private final FallbackConfig fallbackConfig;

    @Inject
    public IgniteLifecycleManager(
            JobOrchestrationService jobOrchestrationService,
            GrpcServerController grpcServerController,
            @IoExecutor ExecutorService ioExecutor,
            @CpuExecutor ExecutorService cpuExecutor,
            ShutdownGracePeriodProvider shutdownTimeoutProvider,
            Provider<GrpcFallbackProxy> grpcFallbackProxyProvider,
            FallbackConfig fallbackConfig
            ) {
        this.jobOrchestrationService = jobOrchestrationService;
        this.grpcServerController = grpcServerController;
        this.ioExecutor = ioExecutor;
        this.cpuExecutor = cpuExecutor;
        this.shutdownGracePeriod = shutdownTimeoutProvider.getShutdownGracePeriod();
        this.grpcFallbackProxyProvider = grpcFallbackProxyProvider;
        this.fallbackConfig = fallbackConfig;
    }

    public void start() throws Exception {
        logger.info("Starting IgniteLifecycleManager...");

        logger.info("Starting JobOrchestrationService...");
        jobOrchestrationService.start();
        logger.info("JobOrchestrationService started successfully");
        
        logger.info("Starting GrpcServerController...");
        grpcServerController.start();
        logger.info("GrpcServerController started successfully");
        
        if (fallbackConfig.isEnabled()) {
            logger.info("Fallback is enabled (GrpcFallbackProxy)...");
        }
        
        logger.info("IgniteLifecycleManager started successfully");
    }

    public void stop() throws Exception {
        logger.info("Stopping IgniteLifecycleManager...");
        
        logger.info("Stopping GrpcServerController...");
        grpcServerController.stop();
        logger.info("GrpcServerController stopped successfully");
        
        if (fallbackConfig.isEnabled() && grpcFallbackProxyProvider.get() != null) {
            logger.info("Shutting down GrpcFallbackProxy...");
            grpcFallbackProxyProvider.get().shutdown();
            logger.info("GrpcFallbackProxy shut down successfully");
        }
        
        logger.info("Shutting down JobOrchestrationService...");
        jobOrchestrationService.shutdown(); // shuts down dispatcher thread
        logger.info("JobOrchestrationService shut down successfully");


        logger.info("Stopping CPU executor...");
        cpuExecutor.shutdown();
        if (!cpuExecutor.awaitTermination(shutdownGracePeriod, TimeUnit.SECONDS)) {
            cpuExecutor.shutdownNow();
        }

        logger.info("Stopping I/O executor...");
        ioExecutor.shutdown();
        if (!ioExecutor.awaitTermination(shutdownGracePeriod, TimeUnit.SECONDS)) {
            ioExecutor.shutdownNow();
        }
        
        logger.info("IgniteLifecycleManager stopped successfully");
    }

    public void blockUntilShutdown() throws InterruptedException {
        grpcServerController.blockUntilShutdown();
    }
}
