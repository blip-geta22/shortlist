package com.shortlist.api.web;

import com.fasterxml.jackson.databind.JsonNode;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class analysisdto {
    private analysisdto() {}

    public record AnalysisRequest(@NotNull UUID profileId, Integer profileVersion) {}

    public record JobResponse(UUID jobId, String status, int attemptCount,
                              UUID analysisId, String eligibilityResult,
                              boolean duplicate, Instant createdAt, Instant finishedAt) {}

    public record RequirementView(UUID id, String category, JsonNode value, String priority,
                                  String evidenceText, int startOffset, int endOffset,
                                  String verificationStatus) {}

    public record DecisionView(UUID id, UUID requirementId, String category,
                               String status, String reasonCode) {}

    /** Transparent skill coverage: confirmed matches out of extracted skills,
     *  required and preferred counted separately. No ATS likelihood score. */
    public record SkillCoverage(int matched, int total) {}

    public record AnalysisResponse(UUID id, UUID jobId, UUID postingId, UUID postingVersionId,
                                   UUID profileSnapshotId, UUID parentAnalysisId, int revisionNo,
                                   String extractorVersion, String ruleVersion,
                                   String eligibilityResult,
                                   SkillCoverage requiredSkills, SkillCoverage preferredSkills,
                                   List<RequirementView> requirements,
                                   List<DecisionView> decisions,
                                   Instant createdAt) {}

    /** Source text plus every evidence span. Offsets are zero-based,
     *  end-exclusive Unicode code points into sourceText; browser code
     *  must convert before slicing UTF-16 strings. */
    public record EvidenceResponse(UUID analysisId, UUID postingVersionId, String sourceText,
                                   List<RequirementView> spans) {}

    public record CorrectionRequest(@NotNull UUID requirementId,
                                    @NotNull JsonNode correctedValue,
                                    @NotBlank @Size(max = 1000) String reason) {}

    public record CorrectionResponse(UUID correctionId, UUID jobId, String status,
                                     boolean duplicate) {}

    public record TrackerRequest(
        @NotBlank @Pattern(regexp = "SAVED|APPLIED|INTERVIEWING|OFFER|REJECTED|WITHDRAWN")
        String status,
        @Size(max = 2000) String note) {}

    public record TrackerResponse(UUID postingId, String status, String note, Instant updatedAt) {}

    public record DashboardResponse(long postingCount, long analysisCount,
                                    Map<String, Long> eligibilityCounts,
                                    Map<String, Long> jobStatusCounts,
                                    Map<String, Long> trackerStatusCounts,
                                    long unknownDecisionCount) {}
}
