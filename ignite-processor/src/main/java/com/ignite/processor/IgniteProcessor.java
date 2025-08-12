package com.ignite.processor;

import com.ignite.processor.config.AppConfig;
import com.ignite.processor.config.ConfigLoader;
import com.ignite.processor.module.ConfigModule;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import com.ignite.processor.DaggerIgniteProcessorComponent;

public class IgniteProcessor {

    private static final Logger log = LoggerFactory.getLogger(IgniteProcessor.class);

    public static void main(String[] args) {
        log.info("IgniteProcessor starting...");
        try {
            boolean ocrMode = Boolean.parseBoolean(System.getenv("OCR_MODE"));
            log.info("Starting in {} mode", ocrMode ? "OCR" : "Document");

            ConfigLoader configLoader = ocrMode ? new ConfigLoader("application-ocr.yml") : new ConfigLoader();
            AppConfig config = configLoader.getConfig();

            IgniteProcessorComponent component = DaggerIgniteProcessorComponent.builder()
                    .configModule(new ConfigModule(config))
                    .build();

            IgniteLifecycleManager lifecycleManager = component.getIgniteLifecycleManager();

            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                try {
                    log.info("Shutdown signal received. Stopping IgniteLifecycleManager...");
                    lifecycleManager.stop();
                } catch (Exception e) {
                    log.error("Error while shutting down IgniteLifecycleManager", e);
                }
            }));

            lifecycleManager.start();
            lifecycleManager.blockUntilShutdown();
        } catch (Exception e) {
            log.error("Failed to start Ignite Processor application", e);
            System.exit(1);
        }

        log.info("IgniteProcessor shutdown complete");
    }
}