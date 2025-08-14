package com.ignite.processor.interceptor;

import io.grpc.*;
import org.slf4j.MDC;

import javax.inject.Inject;
import javax.inject.Singleton;

import com.ignite.processor.common.Constants;

@Singleton
public class TracingClientInterceptor implements ClientInterceptor {

    @Inject
    public TracingClientInterceptor() {
    }

    @Override
    public <ReqT, RespT> ClientCall<ReqT, RespT> interceptCall(
            MethodDescriptor<ReqT, RespT> methodDescriptor,
            CallOptions callOptions,
            Channel channel) {

        return new ForwardingClientCall.SimpleForwardingClientCall<>(
                channel.newCall(methodDescriptor, callOptions)) {

            @Override
            public void start(Listener<RespT> responseListener, Metadata headers) {
                String traceId = MDC.get(Constants.MDC_TRACE_ID);
                if (traceId != null) headers.put(Constants.GRPC_TRACE_ID_KEY, traceId);
                super.start(responseListener, headers);
            }
        };
    }
}
