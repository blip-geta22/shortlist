package com.shortlist.api.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "analysis_jobs")
public class AnalysisJob {
    @Id private UUID id;
    @Column(nullable = false) private String kind;
    @Column(name = "posting_version_id", nullable = false) private UUID postingVersionId;
    @Column(name = "profile_snapshot_id", nullable = false) private UUID profileSnapshotId;
    @Column(name = "parent_analysis_id") private UUID parentAnalysisId;
    @Column(name = "correction_id") private UUID correctionId;
    @Column(name = "extractor_version", nullable = false) private String extractorVersion;
    @Column(name = "rule_version", nullable = false) private String ruleVersion;
    @Column(nullable = false) private String status;
    @Column(name = "attempt_count", nullable = false) private int attemptCount;
    @Column(name = "next_attempt_at", nullable = false) private Instant nextAttemptAt;
    @Column(name = "lease_token") private UUID leaseToken;
    @Column(name = "lease_until") private Instant leaseUntil;
    @Column(name = "idempotency_key", nullable = false, unique = true) private String idempotencyKey;
    @Column(name = "last_error_code") private String lastErrorCode;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;
    @Column(name = "finished_at") private Instant finishedAt;

    protected AnalysisJob() {}
    public AnalysisJob(UUID id, UUID postingVersionId, UUID profileSnapshotId,
                       String extractorVersion, String ruleVersion, String idempotencyKey) {
        this.id = id; this.kind = "EXTRACT";
        this.postingVersionId = postingVersionId;
        this.profileSnapshotId = profileSnapshotId;
        this.extractorVersion = extractorVersion;
        this.ruleVersion = ruleVersion;
        this.status = "QUEUED";
        this.attemptCount = 0;
        this.nextAttemptAt = Instant.now(); this.createdAt = Instant.now();
        this.idempotencyKey = idempotencyKey;
    }
    /** A correction re-evaluation: same posting version and snapshot as the
     *  parent analysis, new revision written by the worker. */
    public static AnalysisJob reevaluate(UUID id, UUID postingVersionId, UUID profileSnapshotId,
                                         UUID parentAnalysisId, UUID correctionId,
                                         String extractorVersion, String ruleVersion,
                                         String idempotencyKey) {
        AnalysisJob job = new AnalysisJob(id, postingVersionId, profileSnapshotId,
            extractorVersion, ruleVersion, idempotencyKey);
        job.kind = "REEVALUATE";
        job.parentAnalysisId = parentAnalysisId;
        job.correctionId = correctionId;
        return job;
    }
    public UUID getId() { return id; }
    public UUID getParentAnalysisId() { return parentAnalysisId; }
    public UUID getCorrectionId() { return correctionId; }
    public String getKind() { return kind; }
    public UUID getPostingVersionId() { return postingVersionId; }
    public UUID getProfileSnapshotId() { return profileSnapshotId; }
    public String getStatus() { return status; }
    public int getAttemptCount() { return attemptCount; }
    public String getIdempotencyKey() { return idempotencyKey; }
    public Instant getCreatedAt() { return createdAt; }
    public Instant getFinishedAt() { return finishedAt; }
}
