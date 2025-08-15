package com.ignite.processor.common;

import io.grpc.Metadata;

public final class Constants {



    private Constants() {}

    public static final Metadata.Key<String> GRPC_TRACE_ID_KEY =
        Metadata.Key.of("x-trace-id", Metadata.ASCII_STRING_MARSHALLER);

    public static final Metadata.Key<String> GRPC_SPAN_ID_KEY =
        Metadata.Key.of("x-span-id", Metadata.ASCII_STRING_MARSHALLER);
    
    // MDC keys for logging
    public static final String MDC_TRACE_ID = "traceId";
    public static final String MDC_SPAN_ID = "spanId";
    public static final String MDC_METHOD = "grpcMethod";
    public static final String MDC_SERVICE = "grpcService";

    public static final String PARSER_SUFFIX = "FileParser";
    public static final String SERVICE_SUFFIX = "GrpcService";
    public static final String SERVER_INTERCEPTOR_SUFFIX = "Interceptor";
    public static final String CLIENT_INTERCEPTOR_SUFFIX = "ClientInterceptor";
    public static final String REQUEST_BUILDER_SUFFIX = "JobRequestBuilder";

    // TODO: Review multipliers
    public static final double PDF_MULTIPLIER = 10.0;
    public static final double DOCX_MULTIPLIER = 5.0;
    public static final double TXT_MULTIPLIER = 1.5;
    public static final double IMAGE_MULTIPLIER = 10.0;
    public static final double DEFAULT_MULTIPLIER = 2.0;
    
    // OCR Parser Constants
    public static final String TESSERACT_DATA_PATH = "/usr/share/tessdata";
    public static final String TESSERACT_LANGUAGE = "eng";
    
    // Llama Parser Constants
    public static final String LLAMA_PYTHON_SCRIPT = "ignite-processor/src/main/java/com/ignite/processor/parser/helper/llama_parser.py";
    public static final int LLAMA_PROCESS_TIMEOUT_SECONDS = 300;
}