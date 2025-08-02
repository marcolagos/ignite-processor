package com.ignite.processor.config;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class AppConfig {

    private GrpcConfig grpc;
    private JobConfig job;
    private FeatureConfig features;
}
