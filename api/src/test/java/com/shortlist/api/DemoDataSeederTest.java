package com.shortlist.api;

import com.shortlist.api.demo.DemoDataSeeder;
import com.shortlist.api.repository.AnalysisJobRepository;
import com.shortlist.api.repository.PostingRepository;
import com.shortlist.api.repository.ProfileRepository;
import com.shortlist.api.repository.UserAccountRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.TestPropertySource;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * The synthetic demo seed creates one demo user with a profile, three demo
 * postings, and one queued analysis job per posting, and re-running it is a
 * no-op. Runs on H2 like the other integration tests; the real PostgreSQL
 * path is covered by PostgresMigrationTest where Docker is available.
 */
@SpringBootTest
@ActiveProfiles("test")
// Own in-memory database: the shared test database is create-drop, and a
// second context seeding into it would disturb the other integration tests.
@TestPropertySource(properties = {
    "shortlist.demo.seed=true",
    "spring.datasource.url=jdbc:h2:mem:shortlist-demo;MODE=PostgreSQL;"
        + "DATABASE_TO_LOWER=TRUE;DB_CLOSE_DELAY=-1"})
class DemoDataSeederTest {

    @Autowired DemoDataSeeder seeder;
    @Autowired UserAccountRepository users;
    @Autowired ProfileRepository profiles;
    @Autowired PostingRepository postings;
    @Autowired AnalysisJobRepository jobs;
    @Autowired PasswordEncoder encoder;

    @Test void seedCreatesSyntheticDemoOnceAndOnlyOnce() {
        // The ApplicationRunner already seeded during context startup, so an
        // explicit second run must report that it changed nothing.
        assertFalse(seeder.seed());

        var demo = users.findByEmail(DemoDataSeeder.DEMO_EMAIL).orElseThrow();
        assertTrue(encoder.matches(DemoDataSeeder.DEMO_PASSWORD, demo.getPasswordHash()));
        assertEquals(1, profiles.findAll().stream()
            .filter(p -> p.getUserId().equals(demo.getId())).count());
        assertEquals(3, postings.findAll().stream()
            .filter(p -> p.getOwnerId().equals(demo.getId())).count());
        assertEquals(3, jobs.findAll().stream()
            .filter(j -> "QUEUED".equals(j.getStatus())).count());
    }
}
