package com.ignite.processor.config;

import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class JobConfig {

    private int taskExecutionTimeout;
    private int maxFileSize;
}
