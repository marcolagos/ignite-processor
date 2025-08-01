package com.ignite.processor.interceptor.helper;

import io.grpc.Metadata;
import io.grpc.MethodDescriptor;

import java.util.UUID;

import static com.ignite.processor.common.Constants.GRPC_TRACE_ID_KEY;

public final class InterceptorUtils {
    
    private InterceptorUtils() {
    }

    public static String getOrGenerateTraceId(Metadata headers) {
        String traceId = headers.get(GRPC_TRACE_ID_KEY);
        if (traceId == null || traceId.isBlank()) {
            traceId = generateTraceId();
        }
        return traceId;
    }

    public static String generateTraceId() {
        return UUID.randomUUID().toString().replace("-", "");
    }

    public static String generateSpanId() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 16);
    }

    public static String extractServiceName(MethodDescriptor<?, ?> methodDescriptor) {
        String fullMethodName = methodDescriptor.getFullMethodName();
        int lastSlashIndex = fullMethodName.lastIndexOf('/');
        if (lastSlashIndex > 0) {
            return fullMethodName.substring(0, lastSlashIndex);
        }
        return fullMethodName;
    }

    public static String extractMethodName(MethodDescriptor<?, ?> methodDescriptor) {
        String fullMethodName = methodDescriptor.getFullMethodName();
        int lastSlashIndex = fullMethodName.lastIndexOf('/');
        if (lastSlashIndex > 0 && lastSlashIndex < fullMethodName.length() - 1) {
            return fullMethodName.substring(lastSlashIndex + 1);
        }
        return fullMethodName;
    }

    public static String formatDuration(long startTime, long endTime) {
        long durationMs = (endTime - startTime) / 1_000_000;
        return durationMs + "ms";
    }
}