package com.shortlist.api;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.httpBasic;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class ApiIntegrationTest {
    @Autowired MockMvc mvc;
    private final ObjectMapper mapper = new ObjectMapper();

    private void register(String email) throws Exception {
        mvc.perform(post("/api/v1/auth/register").contentType(MediaType.APPLICATION_JSON)
                .content("{\"email\":\"" + email + "\",\"password\":\"correct-horse-1\"}"))
            .andExpect(status().isCreated());
    }

    @Test void healthIsPublic() throws Exception {
        mvc.perform(get("/health/live")).andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("UP"));
    }

    @Test void unauthenticatedApiIsRejected() throws Exception {
        mvc.perform(get("/api/v1/postings")).andExpect(status().isUnauthorized());
    }

    @Test void profileAndPostingFlowWithOwnershipAndDedup() throws Exception {
        register("owner@example.com");
        register("other@example.com");

        String profileBody = "{\"graduationMonth\":\"2030-05\",\"degreeLevel\":\"BACHELOR\","
            + "\"fields\":[\"Computer Science\"],\"authorizationCategory\":\"F1\","
            + "\"skills\":[{\"skillKey\":\"Python\",\"proficiency\":\"intermediate\"}]}";
        String created = mvc.perform(post("/api/v1/profiles")
                .with(httpBasic("owner@example.com", "correct-horse-1"))
                .contentType(MediaType.APPLICATION_JSON).content(profileBody))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.version").value(1))
            .andExpect(jsonPath("$.skills[0].skillKey").value("python"))
            .andReturn().getResponse().getContentAsString();
        String profileId = mapper.readTree(created).get("id").asText();

        // Another user cannot read it.
        mvc.perform(get("/api/v1/profiles/" + profileId)
                .with(httpBasic("other@example.com", "correct-horse-1")))
            .andExpect(status().isNotFound());

        // Update bumps to version 2.
        mvc.perform(patch("/api/v1/profiles/" + profileId)
                .with(httpBasic("owner@example.com", "correct-horse-1"))
                .contentType(MediaType.APPLICATION_JSON).content(profileBody))
            .andExpect(status().isOk()).andExpect(jsonPath("$.version").value(2));

        String postingBody = "{\"sourceUrl\":\"https://example.com/jobs/1\",\"title\":\"SWE Intern\","
            + "\"company\":\"Example\",\"jobFamily\":\"swe\","
            + "\"sourceText\":\"Graduating December 2027 to June 2029. Python required.\"}";
        String posting = mvc.perform(post("/api/v1/postings")
                .with(httpBasic("owner@example.com", "correct-horse-1"))
                .contentType(MediaType.APPLICATION_JSON).content(postingBody))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.duplicate").value(false))
            .andReturn().getResponse().getContentAsString();
        String postingId = mapper.readTree(posting).get("id").asText();

        // Same text again is a duplicate no-op.
        mvc.perform(post("/api/v1/postings")
                .with(httpBasic("owner@example.com", "correct-horse-1"))
                .contentType(MediaType.APPLICATION_JSON).content(postingBody))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.duplicate").value(true))
            .andExpect(jsonPath("$.versionNo").value(1));

        // Revised text creates version 2.
        String revised = postingBody.replace("Python required.", "Python and Java required.");
        mvc.perform(post("/api/v1/postings")
                .with(httpBasic("owner@example.com", "correct-horse-1"))
                .contentType(MediaType.APPLICATION_JSON).content(revised))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.versionNo").value(2));

        // List is owner-scoped and paginated.
        mvc.perform(get("/api/v1/postings")
                .with(httpBasic("owner@example.com", "correct-horse-1")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(1));
        mvc.perform(get("/api/v1/postings")
                .with(httpBasic("other@example.com", "correct-horse-1")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.totalElements").value(0));
        mvc.perform(get("/api/v1/postings/" + postingId)
                .with(httpBasic("other@example.com", "correct-horse-1")))
            .andExpect(status().isNotFound());
    
        // Enqueue analysis: 202 first time, same job on repeat, owner-scoped.
        String analysisBody = "{\"profileId\":\"" + profileId + "\"}";
        String job = mvc.perform(post("/api/v1/postings/" + postingId + "/analyses")
                .with(httpBasic("owner@example.com", "correct-horse-1"))
                .contentType(MediaType.APPLICATION_JSON).content(analysisBody))
            .andExpect(status().isAccepted())
            .andExpect(jsonPath("$.status").value("QUEUED"))
            .andExpect(jsonPath("$.duplicate").value(false))
            .andReturn().getResponse().getContentAsString();
        String jobId = mapper.readTree(job).get("jobId").asText();
        mvc.perform(post("/api/v1/postings/" + postingId + "/analyses")
                .with(httpBasic("owner@example.com", "correct-horse-1"))
                .contentType(MediaType.APPLICATION_JSON).content(analysisBody))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.duplicate").value(true))
            .andExpect(jsonPath("$.jobId").value(jobId));
        mvc.perform(get("/api/v1/jobs/" + jobId)
                .with(httpBasic("owner@example.com", "correct-horse-1")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.status").value("QUEUED"));
        mvc.perform(get("/api/v1/jobs/" + jobId)
                .with(httpBasic("other@example.com", "correct-horse-1")))
            .andExpect(status().isNotFound());
    }

    @Test void invalidProfileIsRejected() throws Exception {
        register("valid@example.com");
        mvc.perform(post("/api/v1/profiles")
                .with(httpBasic("valid@example.com", "correct-horse-1"))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"graduationMonth\":\"May 2030\",\"degreeLevel\":\"BACHELOR\","
                    + "\"authorizationCategory\":\"F1\"}"))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.code").value("VALIDATION_ERROR"));
    }
}
