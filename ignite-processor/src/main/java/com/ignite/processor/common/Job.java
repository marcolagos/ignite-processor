package com.ignite.processor.common;

import com.company.fulcrum.proto.common.JobRequest;
import java.time.Instant;

public class Job {

    private static final double PDF_MULTIPLIER = 10.0;
    private static final double DOCX_MULTIPLIER = 5.0;
    private static final double TXT_MULTIPLIER = 1.5;
    private static final double DEFAULT_MULTIPLIER = 2.0;

    private final JobRequest jobRequest;

    private final Instant createdAt;
    private long estimatedMemoryUsage;
    private long actualMemoryUsage;
    private Instant processingStartTime;
    private Instant processingEndTime;

    private String extractedText;
    private boolean requiresOcr;

    public Job(JobRequest jobRequest) {
        this.jobRequest = jobRequest;
        this.createdAt = Instant.now();
        computeEstimatedMemoryUsage();
    }

    private void computeEstimatedMemoryUsage() {
        long fileSize = this.jobRequest.getFileSizeBytes();
        double multiplier = switch (this.jobRequest.getFileType()) {
            case PDF -> PDF_MULTIPLIER;
            case DOCX -> DOCX_MULTIPLIER;
            case TXT -> TXT_MULTIPLIER;
            default -> DEFAULT_MULTIPLIER;
        };

        this.estimatedMemoryUsage = (long) (fileSize * multiplier);
    }

    public JobRequest getJobRequest() {
        return jobRequest;
    }

    public void startTimer() {
        this.processingStartTime = Instant.now();
    }

    public void stopTimer() {
        this.processingEndTime = Instant.now();
    }

    public Instant getCreatedAt() {
        return createdAt;
    }

    public long getEstimatedMemoryUsage() {
        return estimatedMemoryUsage;
    }

    public void setActualMemoryUsage(long actualMemoryUsage) {
        this.actualMemoryUsage = actualMemoryUsage;
    }

    public long getActualMemoryUsage() {
        return this.actualMemoryUsage;
    }

    public Instant getProcessingStartTime() {
        return this.processingStartTime;
    }

    public Instant getProcessingEndTime() {
        return processingEndTime;
    }

    public String getExtractedText() {
        return extractedText;
    }

    public void setExtractedText(String extractedText) {
        this.extractedText = extractedText;
    }

    public boolean requiresOcr() {
        return requiresOcr;
    }

    public void setRequiresOcr(boolean requiresOcr) {
        this.requiresOcr = requiresOcr;
    }
}