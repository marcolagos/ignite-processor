package com.ignite.processor.config;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AppConfig {
    private ServerConfig server;
    private JobConfig job;
    private ParsersConfig parsers;
    private ServicesConfig services;
    private FallbackConfig fallback;
}
