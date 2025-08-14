package com.ignite.processor.fallback;

import com.company.fulcrum.proto.common.JobRequest;
import com.company.fulcrum.proto.common.JobResponse;
import com.company.fulcrum.proto.ignite.IgniteProcessorGrpc;
import com.ignite.processor.config.FallbackConfig;
import com.ignite.processor.interfaces.RemoteFallbackProxy;
import io.grpc.ClientInterceptor;
import io.grpc.ManagedChannel;
import io.grpc.ManagedChannelBuilder;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.annotation.Nullable;
import javax.inject.Inject;
import javax.inject.Singleton;
import java.util.List;
import java.util.concurrent.TimeUnit;

@Singleton
public class RemoteFallbackProxyImpl implements RemoteFallbackProxy {

    public interface JobRequestBuilder {
        JobRequest build(JobRequest originalRequest);
    }

    private static final Logger logger = LoggerFactory.getLogger(RemoteFallbackProxyImpl.class);

    private final JobRequestBuilder jobRequestBuilder;
    private final FallbackConfig fallbackConfig;
    private final ManagedChannel channel;
    private final IgniteProcessorGrpc.IgniteProcessorBlockingStub blockingStub;

    @Inject
    public RemoteFallbackProxyImpl(
            @Nullable JobRequestBuilder jobRequestBuilder, 
            FallbackConfig fallbackConfig,
            List<ClientInterceptor> clientInterceptors) {
        
        this.jobRequestBuilder = jobRequestBuilder;
        this.fallbackConfig = fallbackConfig;
        
        if (!fallbackConfig.isRemoteEnabled()) {
            logger.debug("Remote fallback is disabled, skipping gRPC channel initialization");
            this.channel = null;
            this.blockingStub = null;
            return;
        }
        
        String endpoint = System.getenv("GRPC_CLIENT_URL");
        if (endpoint == null || endpoint.isEmpty()) {
            throw new IllegalStateException("GRPC_CLIENT_URL environment variable must be set");
        }
        
        logger.info("Configuring gRPC fallback proxy with endpoint: {}", endpoint);
        
        this.channel = ManagedChannelBuilder
                .forTarget(endpoint)
                .usePlaintext()
                .build();
        
        IgniteProcessorGrpc.IgniteProcessorBlockingStub stub = IgniteProcessorGrpc
                .newBlockingStub(channel)
                .withDeadlineAfter(fallbackConfig.getRemote().getClient().getGrpc().getTimeoutSeconds(), TimeUnit.SECONDS);
        
        for (ClientInterceptor interceptor : clientInterceptors) {
            stub = stub.withInterceptors(interceptor);
            logger.info("Applied client interceptor: {}", interceptor.getClass().getSimpleName());
        }
        
        this.blockingStub = stub;
    }

    @Override
    public String forward(JobRequest originalRequest) {
        try {
            JobRequest modifiedRequest = jobRequestBuilder.build(originalRequest);
            JobResponse response = blockingStub.processJob(modifiedRequest);

            if (!response.getSuccess()) {
                throw new RuntimeException("Fallback service failed: " + response.getFailureReason());
            }
            return response.getText();
        } catch (Exception e) {
            logger.error("gRPC fallback request failed for job {}", originalRequest.getJobId(), e);
            throw new RuntimeException("gRPC fallback request failed", e);
        }
    }

    @Override
    public void shutdown() {
        try {
            int gracePeriod = fallbackConfig.getRemote() != null && 
                             fallbackConfig.getRemote().getClient() != null &&
                             fallbackConfig.getRemote().getClient().getGrpc() != null ? 
                             fallbackConfig.getRemote().getClient().getGrpc().getShutdownGracePeriodSeconds() : 5;
            
            logger.info("Shutting down gRPC fallback channel with {} second grace period", gracePeriod);
            channel.shutdown().awaitTermination(gracePeriod, TimeUnit.SECONDS);
        } catch (InterruptedException e) {
            logger.error("Error shutting down gRPC fallback channel", e);
            channel.shutdownNow();
        }
    }
}