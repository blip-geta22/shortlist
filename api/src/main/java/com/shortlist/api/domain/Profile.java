package com.shortlist.api.domain;

import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "profiles")
public class Profile {
    @Id private UUID id;
    @Column(name = "user_id", nullable = false) private UUID userId;
    @Column(name = "current_version", nullable = false) private int currentVersion;

    protected Profile() {}
    public Profile(UUID id, UUID userId) { this.id = id; this.userId = userId; this.currentVersion = 1; }
    public UUID getId() { return id; }
    public UUID getUserId() { return userId; }
    public int getCurrentVersion() { return currentVersion; }
    public int bumpVersion() { return ++currentVersion; }
}
