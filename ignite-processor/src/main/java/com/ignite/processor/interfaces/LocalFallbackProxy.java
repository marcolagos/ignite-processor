package com.ignite.processor.interfaces;

import com.company.fulcrum.proto.common.JobRequest;

public interface LocalFallbackProxy {
    String forward(JobRequest originalRequest, byte[] fileData);
    void shutdown();
}
