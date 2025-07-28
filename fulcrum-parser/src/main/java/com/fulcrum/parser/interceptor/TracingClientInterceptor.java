package com.fulcrum.parser.interceptor;

import io.grpc.*;
import org.slf4j.MDC;

import static com.fulcrum.parser.util.GrpcConstants.*;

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
                String spanId = MDC.get(MDC_SPAN_ID);
                String userId = MDC.get(MDC_USER_ID);
                String teamId = MDC.get(MDC_TEAM_ID);

                if (traceId != null) headers.put(GRPC_TRACE_ID_KEY, traceId);
                if (spanId != null) headers.put(GRPC_SPAN_ID_KEY, spanId);
                if (userId != null) headers.put(GRPC_USER_ID_KEY, userId);
                if (teamId != null) headers.put(GRPC_TEAM_ID_KEY, teamId);

                super.start(responseListener, headers);
            }
        };
    }
}
