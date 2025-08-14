package com.ignite.processor.interfaces;

import com.company.fulcrum.proto.common.JobRequest;

public interface RemoteFallbackProxy {
    String forward(JobRequest originalRequest);
    void shutdown();
}
