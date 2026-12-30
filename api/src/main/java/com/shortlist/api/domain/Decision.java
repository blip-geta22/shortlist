package com.shortlist.api.domain;

import jakarta.persistence.*;
import java.util.UUID;

/** One deterministic rule outcome. requirementId is null for synthesized
 *  decisions such as a missing CPT statement resolving to UNKNOWN. */
@Entity
@Table(name = "decisions")
public class Decision {
    @Id private UUID id;
    @Column(name = "analysis_id", nullable = false) private UUID analysisId;
    @Column(name = "requirement_id") private UUID requirementId;
    @Column(nullable = false) private String category;
    @Column(nullable = false) private String status;
    @Column(name = "reason_code", nullable = false) private String reasonCode;

    protected Decision() {}
    public UUID getId() { return id; }
    public UUID getAnalysisId() { return analysisId; }
    public UUID getRequirementId() { return requirementId; }
    public String getCategory() { return category; }
    public String getStatus() { return status; }
    public String getReasonCode() { return reasonCode; }
}
