package com.fulcrum.parser.util;

import io.grpc.Metadata;

/**
 * Constants used for gRPC metadata keys and interceptor configuration
 */
public final class GrpcConstants {
    
    private GrpcConstants() {}

    public static final Metadata.Key<String> GRPC_TRACE_ID_KEY =
        Metadata.Key.of("x-trace-id", Metadata.ASCII_STRING_MARSHALLER);

    public static final Metadata.Key<String> GRPC_PARENT_SPAN_ID_KEY =
        Metadata.Key.of("x-parent-span-id", Metadata.ASCII_STRING_MARSHALLER);

    public static final Metadata.Key<String> GRPC_SPAN_ID_KEY =
        Metadata.Key.of("x-span-id", Metadata.ASCII_STRING_MARSHALLER);

    public static final Metadata.Key<String> GRPC_USER_ID_KEY =
        Metadata.Key.of("x-user-id", Metadata.ASCII_STRING_MARSHALLER);

    public static final Metadata.Key<String> GRPC_TEAM_ID_KEY =
        Metadata.Key.of("x-team-id", Metadata.ASCII_STRING_MARSHALLER);

    public static final Metadata.Key<String> GRPC_REQUEST_TIMESTAMP_KEY =
        Metadata.Key.of("x-request-timestamp", Metadata.ASCII_STRING_MARSHALLER);
    
    // MDC keys for logging
    public static final String MDC_TRACE_ID = "traceId";
    public static final String MDC_SPAN_ID = "spanId";
    public static final String MDC_PARENT_SPAN_ID = "parentSpanId";
    public static final String MDC_CORRELATION_ID = "correlationId";
    public static final String MDC_USER_ID = "userId";
    public static final String MDC_TEAM_ID = "teamId";
    public static final String MDC_METHOD = "grpcMethod";
    public static final String MDC_SERVICE = "grpcService";
    public static final String MDC_REQUEST_DURATION = "requestDuration";
    
    // Default values
    public static final String UNKNOWN_USER = "unknown";
    public static final String UNKNOWN_TEAM = "unknown";
}