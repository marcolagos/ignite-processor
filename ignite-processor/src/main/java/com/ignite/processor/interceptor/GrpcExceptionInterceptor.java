package com.ignite.processor.interceptor;

import io.grpc.ForwardingServerCall;
import io.grpc.ForwardingServerCallListener;
import io.grpc.Metadata;
import io.grpc.ServerCall;
import io.grpc.ServerCallHandler;
import io.grpc.ServerInterceptor;
import io.grpc.Status;
import io.grpc.StatusException;
import io.grpc.StatusRuntimeException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

import javax.inject.Inject;
import javax.inject.Singleton;
import java.util.concurrent.CancellationException;
import java.util.concurrent.TimeoutException;

import com.ignite.processor.common.Constants;

// TODO: cleanup exception handling and logs, balance GrpcExceptionInterceptor and LoggingInterceptor + application logs
@Singleton
public class GrpcExceptionInterceptor implements ServerInterceptor {
    
    private static final Logger log = LoggerFactory.getLogger(GrpcExceptionInterceptor.class);

    @Inject
    public GrpcExceptionInterceptor() {
    }

    @Override
    public <ReqT, RespT> ServerCall.Listener<ReqT> interceptCall(
            ServerCall<ReqT, RespT> call,
            Metadata headers,
            ServerCallHandler<ReqT, RespT> next) {

        ServerCall<ReqT, RespT> wrappedCall = new ExceptionHandlingServerCall<>(call);
        
        try {
            ServerCall.Listener<ReqT> listener = next.startCall(wrappedCall, headers);
            return new ExceptionHandlingListener<>(listener, wrappedCall);
            
        } catch (Exception e) {
            handleException(e, wrappedCall);
            return new ServerCall.Listener<>() {};
        }
    }

    private <ReqT, RespT> void handleException(Throwable throwable, ServerCall<ReqT, RespT> call) {
        String traceId = MDC.get(Constants.MDC_TRACE_ID);

        Status status = switch (throwable) {
            case StatusException e -> e.getStatus();
            case StatusRuntimeException e -> e.getStatus();
            case IllegalArgumentException e -> Status.INVALID_ARGUMENT.withDescription(e.getMessage());
            case TimeoutException ignored -> Status.DEADLINE_EXCEEDED.withDescription("Operation timed out");
            case CancellationException ignored -> Status.CANCELLED.withDescription("Operation was cancelled");
            case SecurityException ignored -> Status.PERMISSION_DENIED.withDescription("Permission denied");
            case UnsupportedOperationException ignored -> Status.UNIMPLEMENTED.withDescription("Operation not supported");
            case OutOfMemoryError ignored -> Status.RESOURCE_EXHAUSTED.withDescription("Out of memory");
            default -> Status.INTERNAL.withDescription("Internal server error");
        };

        if (status.getCode() == Status.Code.INTERNAL || status.getCode() == Status.Code.RESOURCE_EXHAUSTED) {
            log.error("gRPC call failed with internal error. TraceId: {}", traceId, throwable);
        } else {
            log.warn("gRPC call failed. Status: {}, TraceId: {}, Message: {}",
                    status.getCode(), traceId, throwable.getMessage());
        }

        try {
            Metadata trailers = new Metadata();
            if (traceId != null) {
                trailers.put(Constants.GRPC_TRACE_ID_KEY, traceId);
            }
            call.close(status, trailers);
        } catch (Exception e) {
            log.error("Failed to close call with error status", e);
        }
    }

    private static class ExceptionHandlingServerCall<ReqT, RespT>
            extends ForwardingServerCall.SimpleForwardingServerCall<ReqT, RespT> {
        
        ExceptionHandlingServerCall(ServerCall<ReqT, RespT> delegate) {
            super(delegate);
        }
        
        @Override
        public void close(Status status, Metadata trailers) {
            try {
                super.close(status, trailers);
            } catch (Exception e) {
                log.error("Exception while closing call", e);
            }
        }
    }

    private class ExceptionHandlingListener<ReqT, RespT> 
            extends ForwardingServerCallListener.SimpleForwardingServerCallListener<ReqT> {
        
        private final ServerCall<ReqT, RespT> call;
        
        ExceptionHandlingListener(ServerCall.Listener<ReqT> delegate, ServerCall<ReqT, RespT> call) {
            super(delegate);
            this.call = call;
        }
        
        @Override
        public void onMessage(ReqT message) {
            try {
                super.onMessage(message);
            } catch (Exception e) {
                handleException(e, call);
            }
        }
        
        @Override
        public void onHalfClose() {
            try {
                super.onHalfClose();
            } catch (Exception e) {
                handleException(e, call);
            }
        }
        
        @Override
        public void onComplete() {
            try {
                super.onComplete();
            } catch (Exception e) {
                handleException(e, call);
            }
        }
    }
}