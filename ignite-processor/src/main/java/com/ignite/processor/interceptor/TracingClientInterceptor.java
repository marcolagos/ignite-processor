package com.ignite.processor.interceptor;

import io.grpc.*;
import org.slf4j.MDC;

import static com.ignite.processor.common.GrpcConstants.*;

/**
 * Client-side interceptor that propagates trace and context information
 * from MDC into outgoing gRPC metadata headers
 */
public class TracingClientInterceptor implements ClientInterceptor {

    @Override
    public <ReqT, RespT> ClientCall<ReqT, RespT> interceptCall(
            MethodDescriptor<ReqT, RespT> methodDescriptor,
            CallOptions callOptions,
            Channel channel) {

        return new ForwardingClientCall.SimpleForwardingClientCall<ReqT, RespT>(
                channel.newCall(methodDescriptor, callOptions)) {

            @Override
            public void start(Listener<RespT> responseListener, Metadata headers) {
                String traceId = MDC.get(MDC_TRACE_ID);
                if (traceId != null) headers.put(GRPC_TRACE_ID_KEY, traceId);
                super.start(responseListener, headers);
            }
        };
    }
}
