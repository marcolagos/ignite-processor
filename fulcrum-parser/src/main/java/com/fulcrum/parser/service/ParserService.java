package com.fulcrum.parser.service;

import com.company.fulcrum.proto.common.JobRequest;
import com.company.fulcrum.proto.common.JobResponse;
import com.company.fulcrum.proto.parser.ParserServiceGrpc;
import io.grpc.stub.StreamObserver;
import net.devh.boot.grpc.server.service.GrpcService;

@GrpcService
public class ParserService extends ParserServiceGrpc.ParserServiceImplBase {
    @Override
    public void processJob(JobRequest request, StreamObserver<JobResponse> responseObserver) {
        JobResponse response = JobResponse.newBuilder()
                .setJobId(request.getJobId())
                .setSuccess(true)
                .setText("Hello World!")
                .setProcessingTimeSeconds(1.0)
                .setPagesProcessed(0)
                .build();
        responseObserver.onNext(response);
        responseObserver.onCompleted();
    }
}