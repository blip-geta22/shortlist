package com.shortlist.api.domain;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.Instant;
import java.util.UUID;

/** A user correction to one extracted value. The original analysis revision
 *  is never modified; a correction queues a REEVALUATE job that writes a
 *  new revision. */
@Entity
@Table(name = "corrections")
public class Correction {
    @Id private UUID id;
    @Column(name = "requirement_id", nullable = false) private UUID requirementId;
    @Column(name = "user_id", nullable = false) private UUID userId;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "previous_value_json", nullable = false) private String previousValueJson;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "corrected_value_json", nullable = false) private String correctedValueJson;
    @Column(nullable = false) private String reason;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Correction() {}
    public Correction(UUID id, UUID requirementId, UUID userId,
                      String previousValueJson, String correctedValueJson, String reason) {
        this.id = id; this.requirementId = requirementId; this.userId = userId;
        this.previousValueJson = previousValueJson;
        this.correctedValueJson = correctedValueJson;
        this.reason = reason; this.createdAt = Instant.now();
    }
    public UUID getId() { return id; }
    public UUID getRequirementId() { return requirementId; }
    public String getCorrectedValueJson() { return correctedValueJson; }
    public String getReason() { return reason; }
    public Instant getCreatedAt() { return createdAt; }
}
