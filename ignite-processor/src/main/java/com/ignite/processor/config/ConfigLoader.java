package com.ignite.processor.config;

import lombok.Getter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.yaml.snakeyaml.LoaderOptions;
import org.yaml.snakeyaml.Yaml;
import org.yaml.snakeyaml.constructor.Constructor;

import java.io.IOException;
import java.io.InputStream;

public class ConfigLoader {
    
    private static final Logger logger = LoggerFactory.getLogger(ConfigLoader.class);
    private static final String DEFAULT_CONFIG_FILE = "application.yml";

    @Getter
    private final AppConfig config;
    
    public ConfigLoader() {
        this(DEFAULT_CONFIG_FILE);
    }

    public ConfigLoader(String configFile) {
        this.config = loadConfig(configFile);
    }

    private AppConfig loadConfig(String configFile) {
        logger.info("Loading configuration from: {}", configFile);
        
        try (InputStream inputStream = getClass().getClassLoader().getResourceAsStream(configFile)) {
            if (inputStream == null) {
                throw new IllegalStateException("Configuration file not found: " + configFile);
            }
            
            LoaderOptions loaderOptions = new LoaderOptions();
            loaderOptions.setAllowDuplicateKeys(false);
            loaderOptions.setMaxAliasesForCollections(50);
            loaderOptions.setAllowRecursiveKeys(false);
            
            Yaml yaml = new Yaml(new Constructor(AppConfig.class, loaderOptions));
            AppConfig loadedConfig = yaml.load(inputStream);
            
            logger.info("Configuration loaded successfully");
            validateConfig(loadedConfig);
            
            if (loadedConfig.getFeatures() != null) {
                loadedConfig.getFeatures().normalizeKeys();
            }
            
            return loadedConfig;
        } catch (IOException e) {
            throw new IllegalStateException("Failed to load configuration file: " + configFile, e);
        }
    }

    private void validateConfig(AppConfig config) {
        if (config == null) {
            throw new IllegalStateException("Configuration is null");
        }

        if (config.getGrpc() == null || config.getGrpc().getServer() == null) {
            throw new IllegalStateException("gRPC server configuration is missing");
        }

        if (config.getJob() == null) {
            throw new IllegalStateException("job configuration is missing");
        }

        if (config.getFeatures() == null) {
            throw new IllegalStateException("features configuration is missing");
        }
    }
}