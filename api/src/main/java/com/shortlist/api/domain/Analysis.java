package com.shortlist.api.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "analyses")
public class Analysis {
    @Id private UUID id;
    @Column(name = "job_id", nullable = false, unique = true) private UUID jobId;
    @Column(name = "posting_version_id", nullable = false) private UUID postingVersionId;
    @Column(name = "profile_snapshot_id", nullable = false) private UUID profileSnapshotId;
    @Column(name = "parent_analysis_id") private UUID parentAnalysisId;
    @Column(name = "revision_no", nullable = false) private int revisionNo;
    @Column(name = "extractor_version", nullable = false) private String extractorVersion;
    @Column(name = "rule_version", nullable = false) private String ruleVersion;
    @Column(name = "eligibility_result", nullable = false) private String eligibilityResult;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Analysis() {}
    public UUID getId() { return id; }
    public UUID getPostingVersionId() { return postingVersionId; }
    public UUID getProfileSnapshotId() { return profileSnapshotId; }
    public UUID getParentAnalysisId() { return parentAnalysisId; }
    public String getExtractorVersion() { return extractorVersion; }
    public String getRuleVersion() { return ruleVersion; }
    public UUID getJobId() { return jobId; }
    public int getRevisionNo() { return revisionNo; }
    public String getEligibilityResult() { return eligibilityResult; }
    public Instant getCreatedAt() { return createdAt; }
}
