package com.ignite.processor.grpc;

import com.company.fulcrum.proto.common.JobRequest;
import com.company.fulcrum.proto.common.JobResponse;
import com.company.fulcrum.proto.ignite.IgniteProcessorGrpc;
import com.ignite.processor.common.Job;
import com.ignite.processor.config.AppConfig;
import com.ignite.processor.interfaces.JobOrchestrationService;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;

import javax.inject.Inject;
import javax.inject.Singleton;
import java.util.concurrent.CompletableFuture;

@Singleton
public class JobGrpcService extends IgniteProcessorGrpc.IgniteProcessorImplBase {
    
    private final JobOrchestrationService jobOrchestrationService;
    private final AppConfig appConfig;

    @Inject
    public JobGrpcService(JobOrchestrationService jobOrchestrationService, AppConfig appConfig) {
        this.jobOrchestrationService = jobOrchestrationService;
        this.appConfig = appConfig;
    }

    @Override
    public void processJob(JobRequest request, StreamObserver<JobResponse> responseObserver) {
        long maxFileSizeBytes = appConfig.getJob().getMaxFileSizeMb() * 1024L * 1024L; // MB to bytes

        if (request.getFileSizeBytes() > maxFileSizeBytes) {
            responseObserver.onError(
                    Status.INVALID_ARGUMENT
                            .withDescription("File size exceeds max allowed limit of " + appConfig.getJob().getMaxFileSizeMb() + " MB")
                            .asRuntimeException()
            );
            return;
        }

        CompletableFuture<Job> future = jobOrchestrationService.submitJobRequest(request);
        future.whenComplete((job, err) -> {
            if (err != null) {
                responseObserver.onError(
                        Status.INTERNAL
                                .withCause(err)
                                .asRuntimeException()
                );
            } else {
                JobResponse response = JobResponse.newBuilder()
                        .setJobId(job.getJobRequest().getJobId())
                        .setProcessingTimeSeconds(job.getProcessingTime())
                        .setText(job.getExtractedText())
                        .setSuccess(true)
                        .build();
                responseObserver.onNext(response);
                responseObserver.onCompleted();
            }
        });
    }
}