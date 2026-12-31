package com.shortlist.api.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "posting_versions", uniqueConstraints = {
    @UniqueConstraint(columnNames = {"posting_id", "normalized_text_hash"}),
    @UniqueConstraint(columnNames = {"posting_id", "version_no"})})
public class PostingVersion {
    @Id private UUID id;
    @Column(name = "posting_id", nullable = false) private UUID postingId;
    @Column(name = "normalized_text_hash", nullable = false) private String normalizedTextHash;
    // Full posting text (up to 50000 chars per the V1 check constraint), so
    // the column is text, not a default-length varchar.
    @Column(name = "source_text", nullable = false, columnDefinition = "text")
    private String sourceText;
    @Column(name = "captured_at", nullable = false, updatable = false)
    private Instant capturedAt;
    @Column(name = "version_no", nullable = false) private int versionNo;

    protected PostingVersion() {}
    public PostingVersion(UUID id, UUID postingId, String hash, String sourceText, int versionNo) {
        this.id = id; this.postingId = postingId; this.normalizedTextHash = hash;
        this.sourceText = sourceText; this.versionNo = versionNo; this.capturedAt = Instant.now();
    }
    public UUID getId() { return id; }
    public UUID getPostingId() { return postingId; }
    public String getNormalizedTextHash() { return normalizedTextHash; }
    public String getSourceText() { return sourceText; }
    public Instant getCapturedAt() { return capturedAt; }
    public int getVersionNo() { return versionNo; }
}
