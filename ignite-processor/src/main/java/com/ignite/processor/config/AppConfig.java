package com.ignite.processor.config;

import com.ignite.processor.interfaces.BaseConfig;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AppConfig implements BaseConfig {
    private ServerConfig server;
    private JobConfig job;
    private ParsersConfig parsers;
    private ServicesConfig services;
    private FallbackConfig fallback;
    
    @Override
    public void validateConfig() {
        assert server != null : "Server configuration is required";
        assert server.getGrpc() != null : "Server gRPC configuration is required";
        assert job != null : "Job configuration is required";
        assert services != null : "Services configuration is required";
        assert parsers != null : "Parsers configuration is required";
        
        server.validateConfig();
        job.validateConfig();
        parsers.validateConfig();
        services.validateConfig();
        
        if (fallback != null) {
            fallback.validateConfig();
        }
    }
}
