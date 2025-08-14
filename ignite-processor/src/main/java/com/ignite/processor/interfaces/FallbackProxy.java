package com.ignite.processor.interfaces;

import com.company.fulcrum.proto.common.JobRequest;

public interface FallbackProxy {
    String forward(JobRequest originalRequest);
    void shutdown();
}