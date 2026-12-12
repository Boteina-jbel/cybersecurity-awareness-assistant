package com.project.cyberassistant.document.dto;

import com.project.cyberassistant.document.entity.IngestionJob;
import com.project.cyberassistant.document.entity.JobStatus;

import java.time.Instant;
import java.util.UUID;

public record IngestionJobDto(
        UUID id,
        JobStatus status,
        int totalFiles,
        int processedFiles,
        int skippedFiles,
        int failedFiles,
        boolean forceReindex,
        String triggeredBy,
        String summaryMessage,
        Instant startedAt,
        Instant finishedAt
) {
    public static IngestionJobDto from(IngestionJob job) {
        return new IngestionJobDto(
                job.getId(),
                job.getStatus(),
                job.getTotalFiles(),
                job.getProcessedFiles(),
                job.getSkippedFiles(),
                job.getFailedFiles(),
                job.isForceReindex(),
                job.getTriggeredBy(),
                job.getSummaryMessage(),
                job.getStartedAt(),
                job.getFinishedAt()
        );
    }
}
