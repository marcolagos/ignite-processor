package com.ignite.processor.common;

import com.company.fulcrum.proto.common.JobRequest;

import java.time.Duration;
import java.time.Instant;

public class Job {

    // TODO: Read from config file
    private static final double PDF_MULTIPLIER = 10.0;
    private static final double DOCX_MULTIPLIER = 5.0;
    private static final double TXT_MULTIPLIER = 1.5;
    private static final double DEFAULT_MULTIPLIER = 2.0;

    private boolean jobStatus = true;

    private final JobRequest jobRequest;

    private final Instant createdAt;
    private long estimatedMemoryUsage;
    private Instant processingStartTime;
    private Instant processingEndTime;

    private String extractedText;
    private boolean ocrFlag;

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

    public long getLifetimeMillis() {
        Duration duration = Duration.between(createdAt, Instant.now());
        return duration.toMillis();
    }

    public long getProcessingTime() {
        Duration duration = Duration.between(this.processingStartTime, this.processingEndTime);
        return duration.toMillis();
    }

    public long getEstimatedMemoryUsage() {
        return estimatedMemoryUsage;
    }

    public String getExtractedText() {
        return extractedText;
    }

    public void setExtractedText(String extractedText) {
        this.extractedText = extractedText;
    }

    public boolean getOcrFlag() {
        return ocrFlag;
    }

    public void setOcrFlag(boolean requiresOcr) {
        this.ocrFlag = requiresOcr;
    }

    public boolean getJobStatus() {
        return this.jobStatus;
    }

    public void failed() {
        this.jobStatus = false;
    }
}