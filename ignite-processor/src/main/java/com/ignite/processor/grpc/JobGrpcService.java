package com.ignite.processor.grpc;

import com.company.fulcrum.proto.common.JobRequest;
import com.company.fulcrum.proto.common.JobResponse;
import com.company.fulcrum.proto.parser.ParserServiceGrpc;
import com.ignite.processor.common.Job;
import com.ignite.processor.interfaces.JobOrchestrationService;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;

import javax.inject.Inject;
import javax.inject.Singleton;
import java.util.concurrent.CompletableFuture;

@Singleton
public class JobGrpcService extends ParserServiceGrpc.ParserServiceImplBase {
    
    private final JobOrchestrationService jobOrchestrationService;

    @Inject
    public JobGrpcService(JobOrchestrationService jobOrchestrationService) {
        this.jobOrchestrationService = jobOrchestrationService;
    }

    @Override
    public void processJob(JobRequest request, StreamObserver<JobResponse> responseObserver) {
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