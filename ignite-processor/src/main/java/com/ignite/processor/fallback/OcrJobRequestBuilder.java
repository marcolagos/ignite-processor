package com.ignite.processor.fallback;

import com.company.fulcrum.proto.common.FileType;
import com.company.fulcrum.proto.common.JobRequest;

import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class OcrJobRequestBuilder implements RemoteFallbackProxyImpl.JobRequestBuilder {

    @Inject
    public OcrJobRequestBuilder() {}

    @Override
    public JobRequest build(JobRequest originalRequest) {
        return JobRequest.newBuilder(originalRequest)
                .setFileType(FileType.IMAGE)
                .build();
    }
}
