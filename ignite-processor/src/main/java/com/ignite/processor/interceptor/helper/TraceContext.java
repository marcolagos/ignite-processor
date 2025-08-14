package com.ignite.processor.interceptor.helper;

import org.slf4j.MDC;

import com.ignite.processor.common.Constants;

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
        MDC.put(Constants.MDC_TRACE_ID, traceId);
        MDC.put(Constants.MDC_SPAN_ID, spanId);
        MDC.put(Constants.MDC_SERVICE, service);
        MDC.put(Constants.MDC_METHOD, method);
    }
}
