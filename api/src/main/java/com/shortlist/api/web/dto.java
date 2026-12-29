package com.shortlist.api.web;

import jakarta.validation.constraints.*;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

public final class dto {
    private dto() {}

    public record RegisterRequest(
        @Email @NotBlank String email,
        @NotBlank @Size(min = 10, max = 200) String password) {}
    public record RegisterResponse(UUID id, String email) {}

    public record SkillInput(@NotBlank @Size(max = 100) String skillKey,
                             @Size(max = 50) String proficiency) {}

    public record ProfileRequest(
        @NotBlank @Pattern(regexp = "^\\d{4}-(0[1-9]|1[0-2])$", message = "must be YYYY-MM") String graduationMonth,
        @NotBlank @Pattern(regexp = "ASSOCIATE|BACHELOR|MASTER|PHD") String degreeLevel,
        List<@NotBlank @Size(max = 100) String> fields,
        @NotBlank @Pattern(regexp = "US_CITIZEN|PERMANENT_RESIDENT|F1|OTHER|UNSPECIFIED") String authorizationCategory,
        List<SkillInput> skills) {}

    public record ProfileResponse(UUID id, int version, String graduationMonth, String degreeLevel,
                                  List<String> fields, String authorizationCategory,
                                  List<SkillInput> skills) {}

    public record PostingRequest(
        @NotBlank @Size(max = 2000) String sourceUrl,
        @Size(max = 300) String title,
        @Size(max = 300) String company,
        @Size(max = 100) String jobFamily,
        @NotBlank @Size(max = 50000) String sourceText) {}

    public record PostingVersionView(UUID id, int versionNo, String normalizedTextHash, Instant capturedAt) {}

    public record PostingResponse(UUID id, String sourceUrl, String title, String company,
                                  String jobFamily, UUID versionId, int versionNo,
                                  boolean duplicate, List<PostingVersionView> versions) {}

    public record PostingSummary(UUID id, String sourceUrl, String title, String company,
                                 String jobFamily, Instant createdAt) {}

    public record PageResponse<T>(List<T> items, int page, int size, long totalElements, int totalPages) {}
}
