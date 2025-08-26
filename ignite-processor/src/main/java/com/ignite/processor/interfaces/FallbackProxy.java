package com.ignite.processor.interfaces;

import com.company.denarro.proto.common.JobRequest;

public interface FallbackProxy {
    String forward(JobRequest originalRequest);
    void shutdown();
}