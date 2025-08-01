package com.ignite.processor.interceptor;

import com.ignite.processor.interceptor.helper.TraceContext;
import io.grpc.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;

import javax.inject.Inject;
import javax.inject.Singleton;

import static com.ignite.processor.common.GrpcConstants.*;
import static com.ignite.processor.interceptor.helper.InterceptorUtils.*;

@Singleton
public class TracingInterceptor implements ServerInterceptor {

    private static final Logger log = LoggerFactory.getLogger(TracingInterceptor.class);
    
    @Inject
    public TracingInterceptor() {
    }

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
                super.onCancel();

            }

            @Override
            public void onComplete() {
                try {
                    traceContext.applyToMdc();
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