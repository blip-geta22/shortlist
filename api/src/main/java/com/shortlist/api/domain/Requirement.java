package com.shortlist.api.domain;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.util.UUID;

/** One extracted requirement with its exact evidence span. Immutable once written. */
@Entity
@Table(name = "requirements")
public class Requirement {
    @Id private UUID id;
    @Column(name = "analysis_id", nullable = false) private UUID analysisId;
    @Column(nullable = false) private String category;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "normalized_value_json", nullable = false) private String normalizedValueJson;
    @Column(nullable = false) private String priority;
    @Column(name = "evidence_text", nullable = false) private String evidenceText;
    @Column(name = "start_offset", nullable = false) private int startOffset;
    @Column(name = "end_offset", nullable = false) private int endOffset;
    @Column(name = "verification_status", nullable = false) private String verificationStatus;

    protected Requirement() {}
    public UUID getId() { return id; }
    public UUID getAnalysisId() { return analysisId; }
    public String getCategory() { return category; }
    public String getNormalizedValueJson() { return normalizedValueJson; }
    public String getPriority() { return priority; }
    public String getEvidenceText() { return evidenceText; }
    public int getStartOffset() { return startOffset; }
    public int getEndOffset() { return endOffset; }
    public String getVerificationStatus() { return verificationStatus; }
}
