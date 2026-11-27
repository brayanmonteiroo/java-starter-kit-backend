package com.brayanmonteiro.starter.domain.bulk;

import java.time.Instant;

public class BulkJob {
    private final Long id;
    private final BulkJobType type;
    private BulkJobStatus status;
    private final int total;
    private int processed;
    private int failed;
    private final Long requestedBy;
    private final String payloadJson;
    private String errorSummary;
    private final Instant createdAt;
    private Instant updatedAt;
    private Instant finishedAt;

    public BulkJob(Long id, BulkJobType type, BulkJobStatus status, int total, int processed, int failed,
                   Long requestedBy, String payloadJson, String errorSummary,
                   Instant createdAt, Instant updatedAt, Instant finishedAt) {
        this.id = id;
        this.type = type;
        this.status = status;
        this.total = total;
        this.processed = processed;
        this.failed = failed;
        this.requestedBy = requestedBy;
        this.payloadJson = payloadJson;
        this.errorSummary = errorSummary;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.finishedAt = finishedAt;
    }

    public static BulkJob create(BulkJobType type, int total, Long requestedBy, String payloadJson, Instant now) {
        return new BulkJob(null, type, BulkJobStatus.PENDING, total, 0, 0, requestedBy, payloadJson, null, now, now, null);
    }

    public void markRunning(Instant now) {
        this.status = BulkJobStatus.RUNNING;
        this.updatedAt = now;
    }

    public void progress(int processedDelta, int failedDelta, Instant now) {
        this.processed += processedDelta;
        this.failed += failedDelta;
        this.updatedAt = now;
    }

    public void finish(String errorSummary, Instant now) {
        this.errorSummary = errorSummary;
        this.updatedAt = now;
        this.finishedAt = now;
        if (failed == 0) {
            this.status = BulkJobStatus.COMPLETED;
        } else if (processed == 0) {
            this.status = BulkJobStatus.FAILED;
        } else {
            this.status = BulkJobStatus.PARTIAL;
        }
    }

    public Long getId() { return id; }
    public BulkJobType getType() { return type; }
    public BulkJobStatus getStatus() { return status; }
    public int getTotal() { return total; }
    public int getProcessed() { return processed; }
    public int getFailed() { return failed; }
    public Long getRequestedBy() { return requestedBy; }
    public String getPayloadJson() { return payloadJson; }
    public String getErrorSummary() { return errorSummary; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getUpdatedAt() { return updatedAt; }
    public Instant getFinishedAt() { return finishedAt; }
}
