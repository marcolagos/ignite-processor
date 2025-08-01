package com.ignite.processor;

import com.ignite.processor.interfaces.GrpcServerController;
import com.ignite.processor.interfaces.JobOrchestrationService;

import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class IgniteLifecycleManager {

    private final JobOrchestrationService jobOrchestrationService;
    private final GrpcServerController grpcServerController;

    @Inject
    public IgniteLifecycleManager(
            JobOrchestrationService jobOrchestrationService,
            GrpcServerController grpcServerController
    ) {
        this.jobOrchestrationService = jobOrchestrationService;
        this.grpcServerController = grpcServerController;
    }

    public void start() throws Exception {
        jobOrchestrationService.start();
        grpcServerController.start();
    }

    public void stop() throws Exception {
        grpcServerController.stop();
        jobOrchestrationService.shutdown();
    }

    public void blockUntilShutdown() throws InterruptedException {
        grpcServerController.blockUntilShutdown();
    }
}
