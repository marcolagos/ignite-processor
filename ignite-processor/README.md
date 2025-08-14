# parser-service

1. Remove job lifecycle manager as its not needed anymore
2. Cleanup logs so we aren't redundantly logging
3. Clean up interceptors and use OpenTelemetry for gRPC headers
