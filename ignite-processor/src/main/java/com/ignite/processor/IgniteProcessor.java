package com.ignite.processor;

import com.ignite.processor.component.DaggerJobProcessingComponent;
import com.ignite.processor.component.IgniteProcessingComponent;
import com.ignite.processor.interfaces.GrpcServerController;
import com.ignite.processor.interfaces.JobOrchestrationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class IgniteProcessor {
    
    private static final Logger log = LoggerFactory.getLogger(IgniteProcessor.class);

    public static void main(String[] args) {
        try {
            log.info("Initializing Ignite Processor application...");
            IgniteProcessingComponent component = DaggerJobProcessingComponent.create();
            
            // Get the job orchestration service and start it
            JobOrchestrationService orchestrationService = component.getJobOrchestrationService();
            orchestrationService.start();
            log.info("Job orchestration service started successfully");

            GrpcServerController grpcServerManager = component.getGrpcServerManager();
            grpcServerManager.start();
            log.info("gRPC server started on port {}", grpcServerManager.getPort());

            log.info("Ignite Processor application started successfully");
            grpcServerManager.blockUntilShutdown();
            
        } catch (Exception e) {
            log.error("Failed to start Ignite Processor application", e);
            System.exit(1);
        }

        log.info("Ignite Processor application shutdown complete");
    }
}