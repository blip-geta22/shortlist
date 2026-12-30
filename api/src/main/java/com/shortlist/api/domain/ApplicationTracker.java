package com.shortlist.api.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

/** Manual application stage for one posting. Only the user updates this;
 *  the system never applies or marks anything submitted automatically. */
@Entity
@Table(name = "application_tracker", uniqueConstraints =
    @UniqueConstraint(columnNames = {"user_id", "posting_id"}))
public class ApplicationTracker {
    @Id private UUID id;
    @Column(name = "user_id", nullable = false) private UUID userId;
    @Column(name = "posting_id", nullable = false) private UUID postingId;
    @Column(nullable = false) private String status;
    private String note;
    @Column(name = "updated_at", nullable = false) private Instant updatedAt;

    protected ApplicationTracker() {}
    public ApplicationTracker(UUID id, UUID userId, UUID postingId, String status, String note) {
        this.id = id; this.userId = userId; this.postingId = postingId;
        this.status = status; this.note = note; this.updatedAt = Instant.now();
    }
    public void update(String status, String note) {
        this.status = status; this.note = note; this.updatedAt = Instant.now();
    }
    public UUID getId() { return id; }
    public UUID getPostingId() { return postingId; }
    public String getStatus() { return status; }
    public String getNote() { return note; }
    public Instant getUpdatedAt() { return updatedAt; }
}
