package com.fulcrum.parser.interceptor;

import com.fulcrum.parser.util.InterceptorUtils;
import io.grpc.*;
import net.devh.boot.grpc.server.interceptor.GrpcGlobalServerInterceptor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;

import static com.fulcrum.parser.util.GrpcConstants.*;

/**
 * Global gRPC server interceptor for logging incoming gRPC calls
 */
@GrpcGlobalServerInterceptor
@ConditionalOnProperty(value = "grpc.interceptor.log.enabled", havingValue = "true", matchIfMissing = true)
public class LoggingInterceptor implements ServerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(LoggingInterceptor.class);

    @Override
    public <ReqT, RespT> ServerCall.Listener<ReqT> interceptCall(
            ServerCall<ReqT, RespT> call,
            Metadata headers,
            ServerCallHandler<ReqT, RespT> next) {

        final long startTime = System.nanoTime();

        String traceId = MDC.get(MDC_TRACE_ID);
        String spanId = MDC.get(MDC_SPAN_ID);
        String userId = MDC.get(MDC_USER_ID);
        String teamId = MDC.get(MDC_TEAM_ID);
        String serviceName = MDC.get(MDC_SERVICE);
        String methodName = MDC.get(MDC_METHOD);

        if (log.isInfoEnabled()) {
            log.info("gRPC request STARTED: service={}, method={}, trace_id={}, span_id={}, user_id={}, team_id={}, headers={}",
                    serviceName,
                    methodName,
                    traceId, spanId,
                    userId != null ? userId : UNKNOWN_USER,
                    teamId != null ? teamId : UNKNOWN_TEAM,
                    headers);
        }

        ServerCall<ReqT, RespT> wrappedCall = new ForwardingServerCall.SimpleForwardingServerCall<>(call) {
            @Override
            public void close(Status status, Metadata trailers) {
                long endTime = System.nanoTime();
                String duration = InterceptorUtils.formatDuration(startTime, endTime);

                if (status.isOk()) {
                    if (log.isInfoEnabled()) {
                        log.info("gRPC request completed: method={}, trace_id={}, span_id={}, status={}, duration={}",
                                methodName, traceId, spanId, status.getCode(), duration);
                    }
                } else {
                    if (log.isErrorEnabled()) {
                        log.error("gRPC request failed: method={}, trace_id={}, span_id={}, status={}, description={}, duration={}",
                                methodName, traceId, spanId, status.getCode(), status.getDescription(), duration);
                    }
                }
                super.close(status, trailers);
            }
        };

        ServerCall.Listener<ReqT> listener = next.startCall(wrappedCall, headers);

        return new ForwardingServerCallListener.SimpleForwardingServerCallListener<>(listener) {
            @Override
            public void onCancel() {
                long endTime = System.nanoTime();
                String duration = InterceptorUtils.formatDuration(startTime, endTime);
                log.warn("gRPC request cancelled: method={}, trace_id={}, span_id={}, duration={}",
                        methodName, traceId, spanId, duration);
                super.onCancel();
            }
        };
    }
}
