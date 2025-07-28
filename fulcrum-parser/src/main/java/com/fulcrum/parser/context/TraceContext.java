package com.fulcrum.parser.context;

import org.slf4j.MDC;

import static com.fulcrum.parser.util.GrpcConstants.*;

public class TraceContext {
    private final String traceId;
    private final String spanId;
    private final String parentSpanId;
    private final String userId;
    private final String teamId;
    private final String service;
    private final String method;

    public TraceContext(String traceId, String spanId, String parentSpanId,
                        String userId, String teamId, String service, String method) {
        this.traceId = traceId;
        this.spanId = spanId;
        this.parentSpanId = parentSpanId;
        this.userId = userId;
        this.teamId = teamId;
        this.service = service;
        this.method = method;
    }

    public void applyToMdc() {
        MDC.put(MDC_TRACE_ID, traceId);
        MDC.put(MDC_SPAN_ID, spanId);
        if (parentSpanId != null) MDC.put(MDC_PARENT_SPAN_ID, parentSpanId);

        MDC.put(MDC_USER_ID, userId != null ? userId : UNKNOWN_USER);
        MDC.put(MDC_TEAM_ID, teamId != null ? teamId : UNKNOWN_TEAM);

        MDC.put(MDC_SERVICE, service);
        MDC.put(MDC_METHOD, method);
    }
}
