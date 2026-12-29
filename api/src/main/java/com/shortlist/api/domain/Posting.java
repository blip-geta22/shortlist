package com.shortlist.api.domain;

import jakarta.persistence.*;
import java.time.Instant;
import java.util.UUID;

@Entity
@Table(name = "postings")
public class Posting {
    @Id private UUID id;
    @Column(name = "owner_id", nullable = false) private UUID ownerId;
    @Column(name = "source_url", nullable = false) private String sourceUrl;
    private String title;
    private String company;
    @Column(name = "job_family") private String jobFamily;
    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    protected Posting() {}
    public Posting(UUID id, UUID ownerId, String sourceUrl, String title, String company, String jobFamily) {
        this.id = id; this.ownerId = ownerId; this.sourceUrl = sourceUrl;
        this.title = title; this.company = company; this.jobFamily = jobFamily; this.createdAt = Instant.now();
    }
    public UUID getId() { return id; }
    public UUID getOwnerId() { return ownerId; }
    public String getSourceUrl() { return sourceUrl; }
    public String getTitle() { return title; }
    public String getCompany() { return company; }
    public String getJobFamily() { return jobFamily; }
    public Instant getCreatedAt() { return createdAt; }
}
