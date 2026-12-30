package com.shortlist.api.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.shortlist.api.domain.*;
import com.shortlist.api.repository.*;
import com.shortlist.api.web.NotFoundException;
import com.shortlist.api.web.analysisdto.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.*;
import java.util.stream.Collectors;

/**
 * Read side of analyses plus corrections, tracker and dashboard.
 * Ownership is enforced on every path: an analysis is visible only when
 * its posting belongs to the caller. Analysis revisions are immutable;
 * a correction never edits one, it queues a REEVALUATE job.
 */
@Service
public class ResultsService {
    private final PostingRepository postings;
    private final PostingVersionRepository postingVersions;
    private final AnalysisRepository analyses;
    private final AnalysisJobRepository jobs;
    private final RequirementRepository requirements;
    private final DecisionRepository decisions;
    private final CorrectionRepository corrections;
    private final ApplicationTrackerRepository tracker;
    private final ObjectMapper mapper = new ObjectMapper();

    public ResultsService(PostingRepository postings, PostingVersionRepository postingVersions,
                          AnalysisRepository analyses, AnalysisJobRepository jobs,
                          RequirementRepository requirements, DecisionRepository decisions,
                          CorrectionRepository corrections, ApplicationTrackerRepository tracker) {
        this.postings = postings; this.postingVersions = postingVersions;
        this.analyses = analyses; this.jobs = jobs;
        this.requirements = requirements; this.decisions = decisions;
        this.corrections = corrections; this.tracker = tracker;
    }

    private record Owned(Analysis analysis, PostingVersion version, Posting posting) {}

    private Owned ownAnalysis(UUID ownerId, UUID analysisId) {
        Analysis analysis = analyses.findById(analysisId)
            .orElseThrow(() -> new NotFoundException("analysis not found"));
        PostingVersion version = postingVersions.findById(analysis.getPostingVersionId())
            .orElseThrow(() -> new NotFoundException("analysis not found"));
        Posting posting = postings.findByIdAndOwnerId(version.getPostingId(), ownerId)
            .orElseThrow(() -> new NotFoundException("analysis not found"));
        return new Owned(analysis, version, posting);
    }

    private JsonNode parse(String json) {
        try { return mapper.readTree(json); }
        catch (JsonProcessingException e) { return mapper.getNodeFactory().textNode(json); }
    }

    private RequirementView view(Requirement r) {
        return new RequirementView(r.getId(), r.getCategory(), parse(r.getNormalizedValueJson()),
            r.getPriority(), r.getEvidenceText(), r.getStartOffset(), r.getEndOffset(),
            r.getVerificationStatus());
    }

    @Transactional(readOnly = true)
    public AnalysisResponse getAnalysis(UUID ownerId, UUID analysisId) {
        Owned owned = ownAnalysis(ownerId, analysisId);
        Analysis a = owned.analysis();
        List<Requirement> reqs = requirements.findByAnalysisId(a.getId());
        List<Decision> decs = decisions.findByAnalysisId(a.getId());
        Set<UUID> metRequirementIds = decs.stream()
            .filter(d -> "MEETS".equals(d.getStatus()) && d.getRequirementId() != null)
            .map(Decision::getRequirementId).collect(Collectors.toSet());
        return new AnalysisResponse(a.getId(), a.getJobId(), owned.posting().getId(),
            a.getPostingVersionId(), a.getProfileSnapshotId(), a.getParentAnalysisId(),
            a.getRevisionNo(), a.getExtractorVersion(), a.getRuleVersion(),
            a.getEligibilityResult(),
            coverage(reqs, metRequirementIds, "REQUIRED"),
            coverage(reqs, metRequirementIds, "PREFERRED"),
            reqs.stream().map(this::view).toList(),
            decs.stream().map(d -> new DecisionView(d.getId(), d.getRequirementId(),
                d.getCategory(), d.getStatus(), d.getReasonCode())).toList(),
            a.getCreatedAt());
    }

    private SkillCoverage coverage(List<Requirement> reqs, Set<UUID> met, String priority) {
        List<Requirement> skills = reqs.stream()
            .filter(r -> "SKILL".equals(r.getCategory()) && priority.equals(r.getPriority()))
            .toList();
        int matched = (int) skills.stream().filter(r -> met.contains(r.getId())).count();
        return new SkillCoverage(matched, skills.size());
    }

    @Transactional(readOnly = true)
    public EvidenceResponse getEvidence(UUID ownerId, UUID analysisId) {
        Owned owned = ownAnalysis(ownerId, analysisId);
        List<RequirementView> spans = requirements.findByAnalysisId(analysisId).stream()
            .sorted(Comparator.comparingInt(Requirement::getStartOffset))
            .map(this::view).toList();
        return new EvidenceResponse(analysisId, owned.version().getId(),
            owned.version().getSourceText(), spans);
    }

    /**
     * Store the correction and queue a REEVALUATE job. The parent revision
     * stays exactly as it was; the worker copies its requirements forward
     * with the corrected value and writes revision N+1.
     */
    @Transactional
    public CorrectionResponse correct(UUID ownerId, UUID analysisId, CorrectionRequest req) {
        Owned owned = ownAnalysis(ownerId, analysisId);
        Analysis parent = owned.analysis();
        Requirement target = requirements.findById(req.requirementId())
            .filter(r -> r.getAnalysisId().equals(analysisId))
            .orElseThrow(() -> new NotFoundException("requirement not found"));
        String correctedJson;
        try { correctedJson = mapper.writeValueAsString(req.correctedValue()); }
        catch (JsonProcessingException e) {
            throw new IllegalArgumentException("corrected value not serializable", e);
        }
        Correction correction = corrections.save(new Correction(UUID.randomUUID(),
            target.getId(), ownerId, target.getNormalizedValueJson(), correctedJson, req.reason()));
        String key = AnalysisService.idempotencyKey(parent.getPostingVersionId(),
            parent.getProfileSnapshotId()) + ":" + correction.getId();
        var existing = jobs.findByIdempotencyKey(key);
        if (existing.isPresent()) {
            return new CorrectionResponse(correction.getId(), existing.get().getId(),
                existing.get().getStatus(), true);
        }
        AnalysisJob job = jobs.save(AnalysisJob.reevaluate(UUID.randomUUID(),
            parent.getPostingVersionId(), parent.getProfileSnapshotId(),
            parent.getId(), correction.getId(),
            AnalysisService.EXTRACTOR_VERSION, AnalysisService.RULE_VERSION, key));
        return new CorrectionResponse(correction.getId(), job.getId(), job.getStatus(), false);
    }

    /** Manual tracker stage. Upsert; only the posting owner can set it. */
    @Transactional
    public TrackerResponse setTracker(UUID ownerId, UUID postingId, TrackerRequest req) {
        postings.findByIdAndOwnerId(postingId, ownerId)
            .orElseThrow(() -> new NotFoundException("posting not found"));
        ApplicationTracker row = tracker.findByUserIdAndPostingId(ownerId, postingId)
            .map(existing -> { existing.update(req.status(), req.note()); return existing; })
            .orElseGet(() -> new ApplicationTracker(UUID.randomUUID(), ownerId, postingId,
                req.status(), req.note()));
        row = tracker.save(row);
        return new TrackerResponse(row.getPostingId(), row.getStatus(), row.getNote(),
            row.getUpdatedAt());
    }

    @Transactional(readOnly = true)
    public DashboardResponse dashboard(UUID ownerId) {
        List<Posting> own = postings.findByOwnerId(ownerId);
        Set<UUID> ownPostingIds = own.stream().map(Posting::getId).collect(Collectors.toSet());
        Set<UUID> ownVersionIds = ownPostingIds.isEmpty() ? Set.of()
            : postingVersions.findByPostingIdIn(ownPostingIds).stream()
                .map(PostingVersion::getId).collect(Collectors.toSet());
        List<Analysis> ownAnalyses = ownVersionIds.isEmpty() ? List.of()
            : analyses.findByPostingVersionIdIn(ownVersionIds);
        List<AnalysisJob> ownJobs = ownVersionIds.isEmpty() ? List.of()
            : jobs.findByPostingVersionIdIn(ownVersionIds);
        Set<UUID> ownAnalysisIds = ownAnalyses.stream().map(Analysis::getId)
            .collect(Collectors.toSet());
        long unknowns = ownAnalysisIds.isEmpty() ? 0
            : decisions.countByAnalysisIdInAndStatus(ownAnalysisIds, "UNKNOWN");
        return new DashboardResponse(own.size(), ownAnalyses.size(),
            countBy(ownAnalyses, Analysis::getEligibilityResult),
            countBy(ownJobs, AnalysisJob::getStatus),
            countBy(tracker.findByUserId(ownerId), ApplicationTracker::getStatus),
            unknowns);
    }

    private <T> Map<String, Long> countBy(List<T> rows,
                                          java.util.function.Function<T, String> key) {
        return rows.stream().collect(Collectors.groupingBy(key, Collectors.counting()));
    }
}
