package com.ignite.processor.config;

import com.ignite.processor.interfaces.BaseConfig;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class JobConfig implements BaseConfig {

    private int taskExecutionTimeoutSeconds;
    private int maxFileSizeMb;
    
    @Override
    public void validateConfig() {
        assert taskExecutionTimeoutSeconds > 0 : "Task execution timeout must be positive";
        assert maxFileSizeMb > 0 : "Maximum file size must be positive";
    }
}
