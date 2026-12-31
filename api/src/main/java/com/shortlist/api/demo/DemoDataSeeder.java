package com.shortlist.api.demo;

import com.shortlist.api.domain.UserAccount;
import com.shortlist.api.repository.UserAccountRepository;
import com.shortlist.api.service.AnalysisService;
import com.shortlist.api.service.PostingService;
import com.shortlist.api.service.ProfileService;
import com.shortlist.api.web.analysisdto.AnalysisRequest;
import com.shortlist.api.web.dto.PostingRequest;
import com.shortlist.api.web.dto.ProfileRequest;
import com.shortlist.api.web.dto.SkillInput;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

/**
 * Seeds a fully synthetic demo account so a fresh checkout can be explored
 * without registering first. Off by default; Docker Compose turns it on with
 * SHORTLIST_DEMO_SEED=true. Every value here is invented for the demo: the
 * companies, postings, and profile are not real people or real job ads.
 *
 * Idempotent: if the demo user already exists, nothing is created again, so
 * restarting the API never duplicates the demo postings or analysis jobs.
 * Analyses are enqueued through the normal queue, so the worker still has to
 * run for results to appear, exactly as with a real account.
 */
@Component
@ConditionalOnProperty(name = "shortlist.demo.seed", havingValue = "true")
public class DemoDataSeeder implements ApplicationRunner {

    public static final String DEMO_EMAIL = "demo@shortlist.example";
    public static final String DEMO_PASSWORD = "demo-password-123";

    private static final Logger log = LoggerFactory.getLogger(DemoDataSeeder.class);

    private final UserAccountRepository users;
    private final PasswordEncoder encoder;
    private final ProfileService profiles;
    private final PostingService postings;
    private final AnalysisService analyses;

    public DemoDataSeeder(UserAccountRepository users, PasswordEncoder encoder,
                          ProfileService profiles, PostingService postings,
                          AnalysisService analyses) {
        this.users = users;
        this.encoder = encoder;
        this.profiles = profiles;
        this.postings = postings;
        this.analyses = analyses;
    }

    @Override
    public void run(ApplicationArguments args) {
        seed();
    }

    /** Returns true when the demo data was created, false when it already existed. */
    public boolean seed() {
        if (users.existsByEmail(DEMO_EMAIL)) {
            log.info("Demo seed skipped: {} already exists", DEMO_EMAIL);
            return false;
        }
        UserAccount demo = users.save(new UserAccount(
            UUID.randomUUID(), DEMO_EMAIL, encoder.encode(DEMO_PASSWORD)));

        UUID profileId = profiles.create(demo.getId(), new ProfileRequest(
            "2029-05", "BACHELOR", List.of("Computer Science"), "UNSPECIFIED",
            List.of(new SkillInput("python", null),
                    new SkillInput("java", null),
                    new SkillInput("sql", null)))).id();

        for (PostingRequest posting : demoPostings()) {
            UUID postingId = postings.create(demo.getId(), posting).id();
            analyses.enqueue(demo.getId(), postingId, new AnalysisRequest(profileId, null));
        }
        log.info("Seeded synthetic demo account {} with {} postings queued for analysis",
            DEMO_EMAIL, demoPostings().size());
        return true;
    }

    static List<PostingRequest> demoPostings() {
        return List.of(
            new PostingRequest(
                "https://example.com/jobs/example-systems-swe-intern",
                "Software Engineering Intern (synthetic demo)",
                "Example Systems", "SOFTWARE_ENGINEERING",
                """
                Example Systems is hiring a Software Engineering Intern for summer 2027.
                Applicants should be graduating between May 2028 and May 2030 and be
                pursuing a bachelor's degree in computer science or a related field.
                Required skills: Python and SQL. Experience with React is preferred.
                This is a synthetic demo posting, not a real job advertisement."""),
            new PostingRequest(
                "https://example.com/jobs/sample-health-data-intern",
                "Data Engineering Intern (synthetic demo)",
                "Sample Health", "DATA_ENGINEERING",
                """
                Sample Health seeks a Data Engineering Intern. Candidates must be
                graduating by May 2028 with a minimum GPA of 3.5. You will write Java
                services and SQL queries against PostgreSQL. Docker experience is a plus.
                This is a synthetic demo posting, not a real job advertisement."""),
            new PostingRequest(
                "https://example.com/jobs/demo-robotics-embedded-intern",
                "Embedded Systems Intern (synthetic demo)",
                "Demo Robotics", "EMBEDDED",
                """
                Demo Robotics is looking for an Embedded Systems Intern graduating
                between December 2027 and June 2029. A bachelor's degree in computer
                engineering or a related field is required. Required skills: C++ and
                Linux. U.S. citizens only for this role.
                This is a synthetic demo posting, not a real job advertisement."""));
    }
}
