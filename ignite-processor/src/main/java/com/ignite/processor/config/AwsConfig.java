package com.ignite.processor.config;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AwsConfig {
    private String environment;
    private S3Config s3;

    @Getter
    @Setter
    public static class S3Config {
        private String endpoint;
    }
}