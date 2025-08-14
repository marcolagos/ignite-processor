package com.ignite.processor.interceptor;

import com.ignite.processor.interceptor.helper.InterceptorUtils;
import io.grpc.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

import javax.inject.Inject;
import javax.inject.Singleton;

import com.ignite.processor.common.Constants;

@Singleton
public class LoggingInterceptor implements ServerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(LoggingInterceptor.class);

    @Inject
    public LoggingInterceptor() {
    }

    @Override
    public <ReqT, RespT> ServerCall.Listener<ReqT> interceptCall(
            ServerCall<ReqT, RespT> call,
            Metadata headers,
            ServerCallHandler<ReqT, RespT> next) {

        final long startTime = System.nanoTime();

        String traceId = MDC.get(Constants.MDC_TRACE_ID);
        String spanId = MDC.get(Constants.MDC_SPAN_ID);
        String serviceName = MDC.get(Constants.MDC_SERVICE);
        String methodName = MDC.get(Constants.MDC_METHOD);

        if (log.isInfoEnabled()) {
            log.info("gRPC request started: service={}, method={}, trace_id={}, span_id={}, headers={}",
                    serviceName,
                    methodName,
                    traceId, spanId,
                    headers);
        }

        ServerCall<ReqT, RespT> wrappedCall = new ForwardingServerCall.SimpleForwardingServerCall<>(call) {
            @Override
            public void close(Status status, Metadata trailers) {
                long endTime = System.nanoTime();
                String duration = InterceptorUtils.formatDuration(startTime, endTime);

                try {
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
                } finally {
                    MDC.clear();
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
                try {
                    log.warn("gRPC request cancelled: method={}, trace_id={}, span_id={}, duration={}",
                            methodName, traceId, spanId, duration);
                } finally {
                    MDC.clear();
                }
                super.onCancel();
            }
        };
    }
}
