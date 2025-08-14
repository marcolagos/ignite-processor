# parser-service

1. Remove job lifecycle manager as its not needed anymore
2. Cleanup logs so we aren't redundantly logging
3. Clean up interceptors and use OpenTelemetry for gRPC headers
4. Publish dockerfile to github registry
5. Configured Prometheus metrics for queue, job, memory tracking
