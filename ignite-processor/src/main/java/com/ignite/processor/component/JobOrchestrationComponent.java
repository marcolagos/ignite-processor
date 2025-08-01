package com.ignite.processor.component;

import com.ignite.processor.interfaces.JobOrchestrationService;
import javax.inject.Singleton;

@Singleton
public interface JobOrchestrationComponent {
    JobOrchestrationService getJobOrchestrationService();
}
