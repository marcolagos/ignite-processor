package com.ignite.processor;

import com.ignite.processor.component.DaggerIgniteProcessingComponent;
import com.ignite.processor.component.IgniteProcessingComponent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class IgniteProcessor {
    
    private static final Logger log = LoggerFactory.getLogger(IgniteProcessor.class);

    public static void main(String[] args) {
        try {
            IgniteProcessingComponent component = DaggerIgniteProcessingComponent.create();
            IgniteLifecycleManager lifecycleManager = component.getIgniteLifecycleManager();

            lifecycleManager.start();
            lifecycleManager.blockUntilShutdown();

        } catch (Exception e) {
            log.error("Failed to start Ignite Processor application", e);
            System.exit(1);
        }

        log.info("Ignite Processor application shutdown complete");
    }
}