package com.shortlist.api;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Stage 10: results, evidence, corrections, tracker, dashboard.
 * Analysis rows are seeded the way the worker writes them, then read
 * back through the API. Ownership and revision immutability are the
 * properties under test.
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ResultsIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcTemplate jdbc;
    private final ObjectMapper mapper = new ObjectMapper();

    private String registerAndGetId(String email) throws Exception {
        String body = mvc.perform(post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"correct-horse-1\"}"))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        return mapper.readTree(body).get("id").asText();
    }

    @Test void resultsEvidenceCorrectionTrackerDashboard() throws Exception {
        String ownerId = registerAndGetId("results-owner@example.com");
        registerAndGetId("results-other@example.com");

        String profileBody = "{\"graduationMonth\":\"2030-05\",\"degreeLevel\":\"BACHELOR\","
            + "\"fields\":[\"Computer Science\"],\"authorizationCategory\":\"F1\","
            + "\"skills\":[{\"skillKey\":\"python\"}]}";
        String profile = mvc.perform(post("/api/v1/profiles")
                .with(httpBasic("results-owner@example.com", "correct-horse-1"))
                .contentType(MediaType.APPLICATION_JSON).content(profileBody))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        String profileId = mapper.readTree(profile).get("id").asText();

        String source = "Graduating December 2027 to June 2029. Python required. React preferred.";
        String postingBody = "{\"sourceUrl\":\"https://example.com/jobs/results\","
            + "\"title\":\"SWE Intern\",\"company\":\"Example\",\"jobFamily\":\"swe\","
            + "\"sourceText\":\"" + source + "\"}";
        String posting = mvc.perform(post("/api/v1/postings")
                .with(httpBasic("results-owner@example.com", "correct-horse-1"))
                .contentType(MediaType.APPLICATION_JSON).content(postingBody))
            .andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        String postingId = mapper.readTree(posting).get("id").asText();
        String versionId = mapper.readTree(posting).get("versionId").asText();

        String job = mvc.perform(post("/api/v1/postings/" + postingId + "/analyses")
                .with(httpBasic("results-owner@example.com", "correct-horse-1"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"profileId\":\"" + profileId + "\"}"))
            .andExpect(status().isAccepted())
            .andReturn().getResponse().getContentAsString();
        String jobId = mapper.readTree(job).get("jobId").asText();
        String snapshotId = jdbc.queryForObject(
            "SELECT profile_snapshot_id FROM analysis_jobs WHERE id = ?",
            String.class, UUID.fromString(jobId));

        // Seed a completed analysis exactly as the worker writes it.
        UUID analysisId = UUID.randomUUID();
        UUID gradReq = UUID.randomUUID();
        UUID pythonReq = UUID.randomUUID();
        UUID reactReq = UUID.randomUUID();
        Timestamp now = Timestamp.from(Instant.now());
        jdbc.update("UPDATE analysis_jobs SET status = 'SUCCEEDED', finished_at = ? WHERE id = ?",
            now, UUID.fromString(jobId));
        jdbc.update("INSERT INTO analyses (id, job_id, posting_version_id, profile_snapshot_id,"
            + " parent_analysis_id, revision_no, extractor_version, rule_version,"
            + " eligibility_result, created_at) VALUES (?,?,?,?,NULL,1,'baseline-1','1',"
            + "'NOT_A_MATCH_ON_STATED_RULES',?)",
            analysisId, UUID.fromString(jobId), UUID.fromString(versionId),
            UUID.fromString(snapshotId), now);
        jdbc.update("INSERT INTO requirements (id, analysis_id, category, normalized_value_json,"
            + " priority, evidence_text, start_offset, end_offset, verification_status)"
            + " VALUES (?,?, 'GRADUATION', ?, 'REQUIRED', ?, 0, 38, 'VERIFIED')",
            gradReq, analysisId, "{\"earliest\":\"2027-12\",\"latest\":\"2029-06\"}",
            "Graduating December 2027 to June 2029.");
        jdbc.update("INSERT INTO requirements (id, analysis_id, category, normalized_value_json,"
            + " priority, evidence_text, start_offset, end_offset, verification_status)"
            + " VALUES (?,?, 'SKILL', ?, 'REQUIRED', ?, 39, 55, 'VERIFIED')",
            pythonReq, analysisId, "\"python\"", "Python required.");
        jdbc.update("INSERT INTO requirements (id, analysis_id, category, normalized_value_json,"
            + " priority, evidence_text, start_offset, end_offset, verification_status)"
            + " VALUES (?,?, 'SKILL', ?, 'PREFERRED', ?, 56, 72, 'VERIFIED')",
            reactReq, analysisId, "\"react\"", "React preferred.");
        jdbc.update("INSERT INTO decisions (id, analysis_id, requirement_id, category, status,"
            + " reason_code) VALUES (?,?,?,'GRADUATION','DOES_NOT_MEET','GRADUATION_OUTSIDE_RANGE')",
            UUID.randomUUID(), analysisId, gradReq);
        jdbc.update("INSERT INTO decisions (id, analysis_id, requirement_id, category, status,"
            + " reason_code) VALUES (?,?,?,'SKILL','MEETS','SKILL_PRESENT')",
            UUID.randomUUID(), analysisId, pythonReq);
        jdbc.update("INSERT INTO decisions (id, analysis_id, requirement_id, category, status,"
            + " reason_code) VALUES (?,?,?,'SKILL','UNKNOWN','SKILL_NOT_CONFIRMED')",
            UUID.randomUUID(), analysisId, reactReq);
        jdbc.update("INSERT INTO decisions (id, analysis_id, requirement_id, category, status,"
            + " reason_code) VALUES (?,?,NULL,'CPT','UNKNOWN','CPT_NOT_MENTIONED')",
            UUID.randomUUID(), analysisId);

        // Results: owner reads, skill coverage counted separately, other user 404.
        mvc.perform(get("/api/v1/analyses/" + analysisId)
                .with(httpBasic("results-owner@example.com", "correct-horse-1")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.revisionNo").value(1))
            .andExpect(jsonPath("$.eligibilityResult").value("NOT_A_MATCH_ON_STATED_RULES"))
            .andExpect(jsonPath("$.requiredSkills.matched").value(1))
            .andExpect(jsonPath("$.requiredSkills.total").value(1))
            .andExpect(jsonPath("$.preferredSkills.matched").value(0))
            .andExpect(jsonPath("$.preferredSkills.total").value(1))
            .andExpect(jsonPath("$.requirements.length()").value(3))
            .andExpect(jsonPath("$.decisions.length()").value(4));
        mvc.perform(get("/api/v1/analyses/" + analysisId)
                .with(httpBasic("results-other@example.com", "correct-horse-1")))
            .andExpect(status().isNotFound());

        // Evidence: source text plus spans in offset order, owner only.
        mvc.perform(get("/api/v1/analyses/" + analysisId + "/evidence")
                .with(httpBasic("results-owner@example.com", "correct-horse-1")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.sourceText").value(source))
            .andExpect(jsonPath("$.spans[0].startOffset").value(0))
            .andExpect(jsonPath("$.spans[0].evidenceText")
                .value("Graduating December 2027 to June 2029."));
        mvc.perform(get("/api/v1/analyses/" + analysisId + "/evidence")
                .with(httpBasic("results-other@example.com", "correct-horse-1")))
            .andExpect(status().isNotFound());

        // Correction queues REEVALUATE and leaves revision 1 untouched.
        String correctionBody = "{\"requirementId\":\"" + gradReq + "\","
            + "\"correctedValue\":{\"earliest\":\"2027-12\",\"latest\":\"2030-06\"},"
            + "\"reason\":\"Posting addendum extends the window.\"}";
        String correction = mvc.perform(post("/api/v1/analyses/" + analysisId + "/corrections")
                .with(httpBasic("results-owner@example.com", "correct-horse-1"))
                .contentType(MediaType.APPLICATION_JSON).content(correctionBody))
            .andExpect(status().isAccepted())
            .andExpect(jsonPath("$.status").value("QUEUED"))
            .andReturn().getResponse().getContentAsString();
        String reevalJobId = mapper.readTree(correction).get("jobId").asText();
        String kind = jdbc.queryForObject(
            "SELECT kind FROM analysis_jobs WHERE id = ?", String.class,
            UUID.fromString(reevalJobId));
        org.junit.jupiter.api.Assertions.assertEquals("REEVALUATE", kind);
        mvc.perform(get("/api/v1/analyses/" + analysisId)
                .with(httpBasic("results-owner@example.com", "correct-horse-1")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.revisionNo").value(1))
            .andExpect(jsonPath("$.eligibilityResult").value("NOT_A_MATCH_ON_STATED_RULES"));
        mvc.perform(post("/api/v1/analyses/" + analysisId + "/corrections")
                .with(httpBasic("results-other@example.com", "correct-horse-1"))
                .contentType(MediaType.APPLICATION_JSON).content(correctionBody))
            .andExpect(status().isNotFound());

        // Tracker upsert, owner only, invalid status rejected.
        mvc.perform(patch("/api/v1/postings/" + postingId + "/tracker")
                .with(httpBasic("results-owner@example.com", "correct-horse-1"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"SAVED\",\"note\":\"Apply after demo.\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("SAVED"));
        mvc.perform(patch("/api/v1/postings/" + postingId + "/tracker")
                .with(httpBasic("results-owner@example.com", "correct-horse-1"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"APPLIED\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("APPLIED"));
        mvc.perform(patch("/api/v1/postings/" + postingId + "/tracker")
                .with(httpBasic("results-other@example.com", "correct-horse-1"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"SAVED\"}"))
            .andExpect(status().isNotFound());
        mvc.perform(patch("/api/v1/postings/" + postingId + "/tracker")
                .with(httpBasic("results-owner@example.com", "correct-horse-1"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"status\":\"MAYBE\"}"))
            .andExpect(status().isBadRequest());

        // Dashboard aggregates are owner-scoped.
        mvc.perform(get("/api/v1/dashboard")
                .with(httpBasic("results-owner@example.com", "correct-horse-1")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.postingCount").value(1))
            .andExpect(jsonPath("$.analysisCount").value(1))
            .andExpect(jsonPath("$.eligibilityCounts.NOT_A_MATCH_ON_STATED_RULES").value(1))
            .andExpect(jsonPath("$.trackerStatusCounts.APPLIED").value(1))
            .andExpect(jsonPath("$.unknownDecisionCount").value(2));
        mvc.perform(get("/api/v1/dashboard")
                .with(httpBasic("results-other@example.com", "correct-horse-1")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.postingCount").value(0))
            .andExpect(jsonPath("$.analysisCount").value(0));
    }
}
