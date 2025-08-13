package com.ignite.processor.fallback;

import com.company.fulcrum.proto.common.JobRequest;

public interface FallbackProxy {
    String forward(JobRequest originalRequest);
    void shutdown();
}