package com.shortlist.api.domain;

import jakarta.persistence.*;
import java.io.Serializable;
import java.util.Objects;
import java.util.UUID;

@Entity
@Table(name = "profile_snapshot_skills")
@IdClass(ProfileSnapshotSkill.Key.class)
public class ProfileSnapshotSkill {
    @Id @Column(name = "snapshot_id") private UUID snapshotId;
    @Id @Column(name = "skill_key") private String skillKey;
    private String proficiency;
    @Column(nullable = false) private String source;

    protected ProfileSnapshotSkill() {}
    public ProfileSnapshotSkill(UUID snapshotId, String skillKey, String proficiency) {
        this.snapshotId = snapshotId; this.skillKey = skillKey;
        this.proficiency = proficiency; this.source = "SELF_REPORTED";
    }
    public UUID getSnapshotId() { return snapshotId; }
    public String getSkillKey() { return skillKey; }
    public String getProficiency() { return proficiency; }
    public String getSource() { return source; }

    public static class Key implements Serializable {
        private UUID snapshotId;
        private String skillKey;
        public Key() {}
        public Key(UUID snapshotId, String skillKey) { this.snapshotId = snapshotId; this.skillKey = skillKey; }
        @Override public boolean equals(Object o) {
            return o instanceof Key k && Objects.equals(snapshotId, k.snapshotId) && Objects.equals(skillKey, k.skillKey);
        }
        @Override public int hashCode() { return Objects.hash(snapshotId, skillKey); }
    }
}
