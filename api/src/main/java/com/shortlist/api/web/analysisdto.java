package com.shortlist.api.web;

import jakarta.validation.constraints.NotNull;
import java.time.Instant;
import java.util.UUID;

public final class analysisdto {
    private analysisdto() {}

    public record AnalysisRequest(@NotNull UUID profileId, Integer profileVersion) {}

    public record JobResponse(UUID jobId, String status, int attemptCount,
                              UUID analysisId, String eligibilityResult,
                              boolean duplicate, Instant createdAt, Instant finishedAt) {}
}
