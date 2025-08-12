package com.ignite.processor.config;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class JobConfig {

    private int taskExecutionTimeoutSeconds;
    private int maxFileSizeMb;
}
