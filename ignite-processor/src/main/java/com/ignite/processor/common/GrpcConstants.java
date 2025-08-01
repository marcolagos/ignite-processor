package com.ignite.processor.common;

import io.grpc.Metadata;

/**
 * Constants used for gRPC metadata keys and interceptor configuration
 */
public final class GrpcConstants {
    
    private GrpcConstants() {}

    public static final Metadata.Key<String> GRPC_TRACE_ID_KEY =
        Metadata.Key.of("x-trace-id", Metadata.ASCII_STRING_MARSHALLER);

    public static final Metadata.Key<String> GRPC_SPAN_ID_KEY =
        Metadata.Key.of("x-span-id", Metadata.ASCII_STRING_MARSHALLER);

    public static final Metadata.Key<String> GRPC_REQUEST_TIMESTAMP_KEY =
        Metadata.Key.of("x-request-timestamp", Metadata.ASCII_STRING_MARSHALLER);
    
    // MDC keys for logging
    public static final String MDC_TRACE_ID = "traceId";
    public static final String MDC_SPAN_ID = "spanId";
    public static final String MDC_METHOD = "grpcMethod";
    public static final String MDC_SERVICE = "grpcService";
    public static final String MDC_REQUEST_DURATION = "requestDuration";
}