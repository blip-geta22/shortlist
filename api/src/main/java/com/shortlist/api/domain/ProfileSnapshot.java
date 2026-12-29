package com.shortlist.api.domain;

import jakarta.persistence.*;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "profile_snapshots", uniqueConstraints = @UniqueConstraint(columnNames = {"profile_id", "version_no"}))
public class ProfileSnapshot {
    @Id private UUID id;
    @Column(name = "profile_id", nullable = false) private UUID profileId;
    @Column(name = "version_no", nullable = false) private int versionNo;
    @Column(name = "graduation_month", nullable = false) private String graduationMonth;
    @Column(name = "degree_level", nullable = false) private String degreeLevel;
    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "fields_json", nullable = false) private String fieldsJson;
    @Column(name = "authorization_category", nullable = false) private String authorizationCategory;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected ProfileSnapshot() {}
    public ProfileSnapshot(UUID id, UUID profileId, int versionNo, String graduationMonth,
                           String degreeLevel, String fieldsJson, String authorizationCategory) {
        this.id = id; this.profileId = profileId; this.versionNo = versionNo;
        this.graduationMonth = graduationMonth; this.degreeLevel = degreeLevel;
        this.fieldsJson = fieldsJson; this.authorizationCategory = authorizationCategory; this.createdAt = Instant.now();
    }
    public UUID getId() { return id; }
    public UUID getProfileId() { return profileId; }
    public int getVersionNo() { return versionNo; }
    public String getGraduationMonth() { return graduationMonth; }
    public String getDegreeLevel() { return degreeLevel; }
    public String getFieldsJson() { return fieldsJson; }
    public String getAuthorizationCategory() { return authorizationCategory; }
    public Instant getCreatedAt() { return createdAt; }
}
