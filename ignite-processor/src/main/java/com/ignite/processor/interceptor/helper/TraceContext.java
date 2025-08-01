package com.ignite.processor.interceptor.helper;

import org.slf4j.MDC;

import static com.ignite.processor.common.GrpcConstants.*;

public class TraceContext {
    private final String traceId;
    private final String spanId;
    private final String service;
    private final String method;

    public TraceContext(String traceId, String spanId, String service, String method) {
        this.traceId = traceId;
        this.spanId = spanId;
        this.service = service;
        this.method = method;
    }

    public void applyToMdc() {
        MDC.put(MDC_TRACE_ID, traceId);
        MDC.put(MDC_SPAN_ID, spanId);
        MDC.put(MDC_SERVICE, service);
        MDC.put(MDC_METHOD, method);
    }
}
