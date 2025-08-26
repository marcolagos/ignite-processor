package com.ignite.processor.common;

import com.company.denarro.proto.common.JobRequest;
import lombok.Getter;
import lombok.Setter;

import com.ignite.processor.common.Constants;

public class Job {

    @Getter @Setter
    private boolean jobStatus = true;

    @Getter
    private final JobRequest jobRequest;

    @Getter
    private long estimatedMemoryUsage;
    private long processingStartTime;
    private long processingEndTime;

    @Getter @Setter
    private String text;

    @Getter @Setter
    private boolean ocrFlag;

    public Job(JobRequest jobRequest) {
        this.jobRequest = jobRequest;
        computeEstimatedMemoryUsage();
    }

    private void computeEstimatedMemoryUsage() {
        long fileSize = this.jobRequest.getFileSizeBytes();
        double multiplier = switch (this.jobRequest.getFileType()) {
            case PDF -> Constants.PDF_MULTIPLIER;
            case DOCX -> Constants.DOCX_MULTIPLIER;
            case TXT -> Constants.TXT_MULTIPLIER;
            case IMAGE -> Constants.IMAGE_MULTIPLIER;
            default -> Constants.DEFAULT_MULTIPLIER;
        };
        this.estimatedMemoryUsage = (long) (fileSize * multiplier);
    }

    public void startTimer() {
        this.processingStartTime = System.nanoTime();
    }

    public void stopTimer() {
        this.processingEndTime = System.nanoTime();
    }

    public long getProcessingTime() {
        return (processingEndTime - processingStartTime) / 1_000_000L; // ms
    }
}