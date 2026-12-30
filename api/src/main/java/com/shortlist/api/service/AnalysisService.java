package com.shortlist.api.service;

import com.shortlist.api.domain.*;
import com.shortlist.api.repository.*;
import com.shortlist.api.web.NotFoundException;
import com.shortlist.api.web.analysisdto.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.UUID;

/**
 * Enqueues analysis work. The Java API never re-implements eligibility
 * rules; it validates ownership, writes one queued job row, and the
 * Python worker does extraction and evaluation.
 */
@Service
public class AnalysisService {
    public static final String EXTRACTOR_VERSION = "baseline-1";
    public static final String RULE_VERSION = "1";

    private final PostingRepository postings;
    private final PostingVersionRepository postingVersions;
    private final ProfileRepository profiles;
    private final ProfileSnapshotRepository snapshots;
    private final AnalysisJobRepository jobs;
    private final AnalysisRepository analyses;

    public AnalysisService(PostingRepository postings, PostingVersionRepository postingVersions,
                           ProfileRepository profiles, ProfileSnapshotRepository snapshots,
                           AnalysisJobRepository jobs, AnalysisRepository analyses) {
        this.postings = postings; this.postingVersions = postingVersions;
        this.profiles = profiles; this.snapshots = snapshots;
        this.jobs = jobs; this.analyses = analyses;
    }

    public static String idempotencyKey(UUID postingVersionId, UUID profileSnapshotId) {
        return postingVersionId + ":" + profileSnapshotId + ":"
            + EXTRACTOR_VERSION + ":" + RULE_VERSION;
    }

    @Transactional
    public JobResponse enqueue(UUID ownerId, UUID postingId, AnalysisRequest req) {
        Posting posting = postings.findByIdAndOwnerId(postingId, ownerId)
            .orElseThrow(() -> new NotFoundException("posting not found"));
        Profile profile = profiles.findByIdAndUserId(req.profileId(), ownerId)
            .orElseThrow(() -> new NotFoundException("profile not found"));
        int version = req.profileVersion() != null
            ? req.profileVersion() : profile.getCurrentVersion();
        ProfileSnapshot snapshot = snapshots.findByProfileIdAndVersionNo(profile.getId(), version)
            .orElseThrow(() -> new NotFoundException("profile version not found"));
        PostingVersion postingVersion = postingVersions
            .findFirstByPostingIdOrderByVersionNoDesc(posting.getId())
            .orElseThrow(() -> new NotFoundException("posting version not found"));

        String key = idempotencyKey(postingVersion.getId(), snapshot.getId());
        var existing = jobs.findByIdempotencyKey(key);
        if (existing.isPresent()) {
            return view(existing.get(), true);
        }
        AnalysisJob job = jobs.save(new AnalysisJob(UUID.randomUUID(),
            postingVersion.getId(), snapshot.getId(),
            EXTRACTOR_VERSION, RULE_VERSION, key));
        return view(job, false);
    }

    @Transactional(readOnly = true)
    public JobResponse getJob(UUID ownerId, UUID jobId) {
        AnalysisJob job = jobs.findById(jobId)
            .orElseThrow(() -> new NotFoundException("job not found"));
        // Ownership: the job's posting version must belong to the caller.
        PostingVersion pv = postingVersions.findById(job.getPostingVersionId())
            .orElseThrow(() -> new NotFoundException("job not found"));
        postings.findByIdAndOwnerId(pv.getPostingId(), ownerId)
            .orElseThrow(() -> new NotFoundException("job not found"));
        return view(job, false);
    }

    private JobResponse view(AnalysisJob job, boolean duplicate) {
        Analysis analysis = analyses.findByJobId(job.getId()).orElse(null);
        return new JobResponse(job.getId(), job.getStatus(), job.getAttemptCount(),
            analysis != null ? analysis.getId() : null,
            analysis != null ? analysis.getEligibilityResult() : null,
            duplicate, job.getCreatedAt(), job.getFinishedAt());
    }
}
