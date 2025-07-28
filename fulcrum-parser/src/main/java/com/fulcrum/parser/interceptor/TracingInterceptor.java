package com.fulcrum.parser.interceptor;

import com.fulcrum.parser.context.TraceContext;
import io.grpc.*;
import net.devh.boot.grpc.server.interceptor.GrpcGlobalServerInterceptor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

import static com.fulcrum.parser.util.GrpcConstants.*;
import static com.fulcrum.parser.util.InterceptorUtils.*;

/**
 * Generates or extracts incoming gRPC metadata and sets them into MDC
 */
@GrpcGlobalServerInterceptor
public class TracingInterceptor implements ServerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(TracingInterceptor.class);

    @Override
    public <ReqT, RespT> ServerCall.Listener<ReqT> interceptCall(
            ServerCall<ReqT, RespT> call,
            Metadata headers,
            ServerCallHandler<ReqT, RespT> next) {

        String traceId = getOrGenerateTraceId(headers);
        String spanId = generateSpanId();

        TraceContext traceContext = new TraceContext(
                traceId,
                spanId,
                headers.get(GRPC_PARENT_SPAN_ID_KEY),
                headers.get(GRPC_USER_ID_KEY),
                headers.get(GRPC_TEAM_ID_KEY),
                extractServiceName(call.getMethodDescriptor()),
                extractMethodName(call.getMethodDescriptor())
        );
        traceContext.applyToMdc();

        // outgoing responses from fulcrum parser
        ServerCall<ReqT, RespT> tracedCall = new ForwardingServerCall.SimpleForwardingServerCall<ReqT, RespT>(call) {
            @Override
            public void sendHeaders(Metadata responseHeaders) {
                responseHeaders.put(GRPC_TRACE_ID_KEY, traceId);
                responseHeaders.put(GRPC_SPAN_ID_KEY, spanId);
                super.sendHeaders(responseHeaders);
            }

            @Override
            public void close(Status status, Metadata trailers) {
                trailers.put(GRPC_TRACE_ID_KEY, traceId);
                trailers.put(GRPC_SPAN_ID_KEY, spanId);
                super.close(status, trailers);
            }
        };

        ServerCall.Listener<ReqT> listener = next.startCall(tracedCall, headers);

        // for grpc on new thread
        return new ForwardingServerCallListener.SimpleForwardingServerCallListener<>(listener) {
            @Override
            public void onMessage(ReqT message) {
                traceContext.applyToMdc();
                super.onMessage(message);
            }

            @Override
            public void onHalfClose() {
                traceContext.applyToMdc();
                super.onHalfClose();
            }

            @Override
            public void onCancel() {
                traceContext.applyToMdc();
                log.debug("Request cancelled trace_id={} span_id={}", traceId, spanId);
                super.onCancel();
            }

            @Override
            public void onComplete() {
                try {
                    traceContext.applyToMdc();
                    log.debug("Request complete trace_id={} span_id={}", traceId, spanId);
                    super.onComplete();
                } finally {
                    MDC.clear();
                }
            }

            @Override
            public void onReady() {
                traceContext.applyToMdc();
                super.onReady();
            }
        };
    }
}