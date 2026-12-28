# Shortlist: Evidence-backed AI decision intelligence platform
**Build specification for Dave | December 27, 2026, revised December 28 | Proposed. Milestone 1 drafted, awaiting Dave's review**

Revision 2: immutable profile snapshots and analysis revisions; rules run only in the Python worker; full idempotency key; lease tokens; defined evidence offsets; no-conditions case; 12-day scope split into core and stretch.

## 1. Decision: the project to build

Build Shortlist as a full-stack, asynchronous document intelligence system that converts unstructured job descriptions into verified, structured requirements and personalized, explainable decisions. This is a recruiting product for applicants, not an employer screening tool. It must never submit an application or claim to certify immigration eligibility.

The product must answer three questions better than a normal job tracker:
1. Which explicit requirements does my profile meet, miss, or need to clarify?
2. What exact source text supports every conclusion?
3. What changed when a posting or a profile changes, and why?

A normal user flow: paste a public job description and its URL, choose a demo applicant profile, submit analysis, watch its status, view requirement cards with evidence, edit a mistaken extraction, and compare the revised result with the original. Add the role to a personal tracker and see a dashboard of opportunities by fit, category, deadline, and missing skills.

Example: an applicant expected to graduate May 2030 sees a role that requires graduation in December 2027 to June 2029. The rule result is DOES_NOT_MEET for graduation. If CPT is not mentioned, the work authorization result is UNKNOWN, never automatically eligible. An explicit employer CPT policy is separate from school approval. A role can have a strong technical match and an unresolved authorization condition simultaneously.

This is an upgrade of the earlier Shortlist idea, not a second résumé-matching toy. The engineering differentiator is durable asynchronous processing, evidence validation, versioned decisions, repeatable evaluation, and secure access. The interface should make those properties visible in a live demo.

## 2. Why this project wins: audit of 100 distinct employer-hosted postings

Sample collected Dec 27, 2026: 38 general SWE/product/backend, 12 AI/ML, 10 data/analytics, 21 infrastructure/security/QA, 9 robotics/embedded/test, and 10 quant/trading or quant software. Selected from readable employer career listings in the US Summer 2027 recruiting cycle; a few current seasonal/2027-board listings do not publish exact cohort dates and two have conflicting date wording. Excluded duplicate listing IDs, pages that only displayed job boards, and foreign postings. Some roles have junior/senior, graduate degree, GPA, citizenship or sponsorship barriers; this is a skills study, NOT 100 eligible applications. It is a purposive sample weighted toward searchable employer ATS pages, not a statistically random labor market survey.

Counts below are observed mentions normalized to skill groups, one occurrence max per posting per group. Candidate criteria includes named alternatives and examples, not a statement that every language is mandatory. Preferred includes explicitly labeled bonus/preferred sections and lines saying a skill is desirable. Responsibilities/other are job tasks or role-specific stack mentions outside candidate criteria. Categories may overlap within a posting. Explicit mentions do not reveal any company's ATS weighting. Some postings use informal headings, so category counts are best-effort rather than definitive mandatory-versus-optional labels. The companion CSV identifies every source and its coded skills; the skill frequency CSV contains the per-family results.

| Skill group | Any role text | Candidate criteria | Preferred/bonus | Duties/other |
|---|---:|---:|---:|---:|
| Communication / collaboration | 78 | 53 | 6 | 55 |
| Python | 64 | 52 | 12 | 14 |
| Testing / QA | 49 | 13 | 11 | 40 |
| Problem-solving / analytical thinking | 43 | 33 | 10 | 10 |
| Performance / scalability / reliability | 42 | 5 | 5 | 38 |
| Ownership / projects | 40 | 16 | 14 | 17 |
| Cloud (AWS/Azure/GCP) | 38 | 13 | 19 | 18 |
| Documentation / code review | 35 | 3 | 3 | 32 |
| SQL / relational databases | 32 | 19 | 11 | 9 |
| Algorithms / data structures / OOP | 32 | 26 | 6 | 4 |
| JavaScript or TypeScript | 30 | 24 | 5 | 9 |
| C/C++ | 29 | 25 | 5 | 1 |
| Java | 28 | 26 | 3 | 5 |
| Debugging / troubleshooting | 28 | 6 | 4 | 23 |
| Monitoring / observability | 26 | 2 | 5 | 20 |
| AWS | 25 | 9 | 14 | 5 |
| APIs / integrations | 24 | 10 | 11 | 16 |
| AI-assisted development | 23 | 10 | 8 | 15 |
| Data engineering / pipelines | 22 | 6 | 1 | 22 |
| Git / source control | 21 | 10 | 10 | 3 |
| LLMs / generative or agentic AI | 21 | 10 | 7 | 15 |
| Web / full stack | 21 | 7 | 9 | 14 |
| CI/CD / build & deployment automation | 19 | 2 | 6 | 15 |
| ML / statistical modeling | 19 | 6 | 5 | 13 |
| Distributed systems / concurrency / messaging | 18 | 5 | 6 | 10 |
| Dashboards / visualization | 18 | 5 | 7 | 15 |
| Linux / Unix | 17 | 10 | 7 | 1 |
| Security / auth / access controls | 16 | 13 | 4 | 13 |
| Statistics / probability / quantitative analysis | 16 | 13 | 2 | 7 |
| Go or Rust | 15 | 14 | 1 | 1 |
| Hardware / embedded | 13 | 4 | 8 | 7 |
| React | 12 | 5 | 5 | 6 |
| Azure or GCP | 12 | 4 | 5 | 5 |
| Docker / containers | 12 | 5 | 5 | 4 |
| NoSQL / key-value storage | 10 | 1 | 7 | 2 |
| Kubernetes | 10 | 1 | 3 | 6 |
| C#/.NET | 9 | 7 | 2 | 2 |
| Excel | 8 | 7 | 1 | 2 |
| HTML / CSS | 4 | 4 | 0 | 0 |
| Spring / Spring Boot | 2 | 1 | 1 | 2 |

Interpretation:
- Highest leverage: Python, tested software, collaboration, performance, data structures and SQL. Dave already has Python, algorithmic projects, measured performance and CI evidence. Repeating the same benchmark project has diminishing returns.
- Cloud, Java/TypeScript, APIs, SQL databases, operational deployment, and a visible frontend are the largest complementary gaps. A real product also proves communication and ownership.
- AWS is named by 25/100; Docker by 12, React by 12, Spring by 2. Spring is NOT a universal requirement. Use it because a well-built Java backend fills the Java gap and directly matches employers such as ENFOS and GoFundMe, while React/TypeScript provides multi-role web experience. Do not add a second frontend or cloud provider to inflate the skills list.
- Preferred tools matter; cloudy lists still do not guarantee a screen. Distinct role-specific depth matters: quant demands probability/statistics, C++ and research; robotics demands hardware, control and system tests; security demands secure coding, IAM and monitoring. Existing SwarmPilot and TraceRelay remain valuable in these niches. Shortlist is a broad SWE/backend/data/applied-AI project, not a substitute for real quantitative finance or embedded systems work.

Representative official evidence:
- [ENFOS SWE](https://job-boards.greenhouse.io/enfos/jobs/4547269009): Java/Spring Boot, React/TypeScript, SQL/PostgreSQL, Docker, Linux, CI/CD, AI-enabled document processing.
- [GoFundMe SWE](https://job-boards.greenhouse.io/gofundme/jobs/8380406): Java/Python/Spring Boot backend and React/TypeScript frontend, Git/Bitbucket/Agile, AWS as preferred.
- [CarGurus SWE](https://job-boards.greenhouse.io/ecjobb/jobs/8231504): Java/TypeScript/Python, algorithms, tested applications and AWS/frontend/AI tool bonuses.
- [Prophet AI Foundry](https://job-boards.greenhouse.io/prophet/jobs/4765482005): real end-to-end web app, SQL/API/deployment, AI evaluation, authentication, Docker and CI/CD.
- [Figure developer productivity](https://job-boards.greenhouse.io/figureai/jobs/4736955006): automation and infrastructure tooling.
- [DoorDash SWE](https://job-boards.greenhouse.io/doordashusa/jobs/8171041): SQL/OOP/algorithms/unit tests and monitoring/deployment/CI/APIs preferred; its graduation window rules Dave out for this posting.
- [Everpure SWE](https://job-boards.greenhouse.io/purestorage/jobs/8249749): C++, engineering fundamentals, unit/integration tests and measurable performance. TraceRelay remains the stronger first project here.
- [ICONIQ AI Engineering](https://job-boards.greenhouse.io/iconiqhandshake/jobs/8386455): Python, APIs, databases, AI agent workflows, evaluations, logging and monitoring; the study does not assert Dave meets all conditions.

## 3. Exact architecture

```
React / TypeScript web app
          | HTTPS, JSON, authenticated session
          v
Java / Spring Boot REST API
          |                          |
          | PostgreSQL               | durable asynchronous job
          v                          v
   users, profiles, postings       AWS SQS (optional production adapter)
   analyses, evidence, changes      or local PostgreSQL-backed worker queue
          ^                          |
          |                          v
          +-------------------- Python analysis worker
                                 1. baseline pattern extraction
                                 2. optional LLM structured extraction
                                 3. source-span validation
                                 4. deterministic eligibility evaluator
                                 5. persist result and metrics
```

Use a modular Spring Boot API and one Python worker, not six microservices. Treat the worker as an actual independent processing component that can be stopped/restarted and process multiple jobs. React talks only to the Java API. The worker should not expose a public HTTP endpoint. Both use a shared Postgres schema; use a narrow DB role for worker writes. Keep the queue implementation modest: MVP Postgres job rows and atomic claim with `FOR UPDATE SKIP LOCKED`; upgrade to real AWS SQS/DLQ using a thin adapter only after the local system is reliable. If you choose SQS, use a transactional outbox so the database insert and enqueue can recover from crashes; SQS at-least-once delivery means business writes must be idempotent. Do not claim SQS or distributed-system production scale unless actually deployed and tested.

### Stack and rationale

| Component | Technology | Demonstrates |
|---|---|---|
| Frontend | React, TypeScript, Vite, accessible HTML/CSS, React Router | UI engineering, TypeScript, API integration, product quality |
| API | Java, Spring Boot, Spring Web, Spring Data JPA, Spring Security, Bean Validation | Java OOP, service/API design, authentication, structured error handling |
| Database | PostgreSQL, Flyway migrations, JDBC/JPA | SQL, relational modeling, indexes, transactions, query optimization |
| Worker | Python, pydantic, regex, optional LLM SDK, pytest | Python data pipelines, parsing, AI, quality evaluation |
| Async | DB-backed queue at MVP; real SQS + DLQ after working adapter | concurrency, retries, idempotency, failover recovery, messaging |
| Tests | JUnit 5, Mockito, Testcontainers PostgreSQL, pytest, Playwright | unit/integration/E2E testing, regression prevention |
| Build | Maven, npm, Git, Docker Compose, GitHub Actions | software lifecycle, containers, CI/CD, reproducible builds |
| Deployment | AWS EC2 or explicitly verified inexpensive deployment; optional SQS, S3 only for necessary public source documents; CloudWatch or structured application logs | cloud, IAM, deployment, monitoring |
| Measurement | k6 or Locust, SQL EXPLAIN ANALYZE, structured JSON event logs | stress testing, performance, root cause analysis |
| Documentation | OpenAPI, architecture diagram, ADRs, README, test report | stakeholder communication, system design, engineering judgment |

Do not add Kafka, Kubernetes, GraphQL, MongoDB, a second cloud, a new vector DB, or an artificial payment feature in the first 14 days. They must solve actual problems before entering the stack. The audit does not justify doing everything.

## 4. Product requirements and acceptance criteria

### Public job intake
- Registered user pastes an official URL and its currently visible description. No scraping, browser automation, auto-apply, or external account credentials.
- Normalize trim/line endings; hash normalized text (SHA-256) and record original source URL, date captured and version. Same text on same user's posting is a no-op; genuinely revised text creates a version.
- Reject oversized input and invalid URLs. Do not fetch an arbitrary user-supplied URL on the server (avoids SSRF).
- Return an analysis ID and pending status quickly; never block the web request on an LLM call.

### Extraction
- Extract role title, company, location, dates, class year, grad range, degree, field, GPA threshold, language/skills, required vs preferred, work-authorization wording and explicit exclusions.
- Every extracted item has a category, normalized value, priority, original exact quote and offsets into the stored source text, extraction version, validation status and optional model confidence. For evidence use an exact substring; never manufacture supporting text. No evidence = UNKNOWN.
- Treat a posting as untrusted data: never execute commands/instructions inside it, never allow it to change the system prompt or send data outward. Never send private profile data to a third-party model.
- Baseline: explicit patterns + date normalization + named-skills dictionary. LLM challenger: strict structured JSON output, schema validation, evidence-span verification, limited retries, no tool access. When malformed output or missing quote occurs, do not invent a result. Mark NEEDS_REVIEW.

### Deterministic evaluator
- Inputs: an immutable profile snapshot with graduation month/year, degree level, study areas, skill tags (self-reported, not validated by the app), and work authorization category. Use synthetic example profiles in the public demo; do not ask for passports, immigration documents or actual resumes.
- The evaluator exists only in the Python worker. The Java API never re-implements rules; it enqueues work.
- If no hard condition was extracted, the result is NEEDS_REVIEW, not MEETS_STATED_RULES. An extraction that found nothing is not evidence of no restrictions.
- A condition with unverified evidence, or conflicting statements in one category, resolves to UNKNOWN.
- Evidence offsets are zero-based, end-exclusive Unicode code points in the normalized source text. Java (UTF-16) and browser code must convert.
- For each explicit condition output MEETS, DOES_NOT_MEET, UNKNOWN, or NOT_APPLICABLE. Required vs preferred stay distinct. Missing information is not an automatic pass.
- Hard excludes (graduation, citizenship where explicitly stated, work authorization restriction) are separate from skill match. No visa legal advice; employer policy versus applicant authorization are different fields.
- Eligibility result: any explicit mismatch = NOT_A_MATCH_ON_STATED_RULES; else any unresolved required condition = NEEDS_REVIEW; otherwise MEETS_STATED_RULES. The last means the description has no known mismatch, not permission to work or a prediction of acceptance.
- Skill coverage is a transparent count of confirmed matching items among extracted required and preferred skills, displayed separately. No arbitrary ATS likelihood score and no hidden keyword stuffing.
- Student manually confirms or corrects extraction. A correction is stored with author, time and reason, then queues a REEVALUATE job that writes a new analysis revision. Earlier revisions are never modified. Treat user edits as evidence-grounded corrections rather than blindly training on them.

### Dashboard
- Status: queued/running/succeeded/failed/needs review.
- List filters: match status, company, role family, date, location, visa wording, missing preferred skills, application stage.
- Detail view includes source link, evidence drawer with highlighted text, explicit unknowns and changed versions. Sort and paginate at the API, not solely in browser.
- Analytics: count roles by family; skills recurring in the user's imported postings; breakdown of rejected vs unknown reasons; revisions. Charts must not imply market-wide prevalence from one user.
- Public demo has seeded synthetic/sample jobs and profiles. No personal student information published. Support a resettable guest demo or test account.

## 5. Database schema (initial design)

Use UUID IDs, timezone-aware timestamps, foreign keys and ownership constraints. Use normalized typed columns for common filters; JSONB for narrow model payloads and evidence metadata, not as a replacement for every relational table.

- `users(id, email_unique, password_hash_or_external_subject, created_at)` (or established auth provider; never plaintext passwords).
- `profiles(id, user_id, current_version)`.
- `profile_snapshots(id, profile_id, version_no, graduation_month, degree_level, fields_json, authorization_category, created_at)`, unique(profile_id, version_no). Never updated.
- `profile_snapshot_skills(snapshot_id, skill_key, proficiency, source, primary key(snapshot_id, skill_key))`.
- `postings(id, owner_id, source_url, title, company, job_family, created_at)`.
- `posting_versions(id, posting_id, normalized_text_hash, source_text, captured_at, version_no)`, unique(posting_id, normalized_text_hash).
- `analysis_jobs(id, kind, posting_version_id, profile_snapshot_id, parent_analysis_id, correction_id, extractor_version, rule_version, status, attempt_count, next_attempt_at, lease_token, lease_until, idempotency_key UNIQUE, last_error_code, created_at, finished_at)`. This is the queue.
- `analyses(id, job_id UNIQUE, posting_version_id, profile_snapshot_id, parent_analysis_id, revision_no, extractor_version, rule_version, eligibility_result, created_at)`. Immutable results.
- `requirements(id, analysis_id, category, normalized_value_json, priority, evidence_text, start_offset, end_offset, verification_status)`. A new revision copies rows forward with the correction applied.
- `decisions(id, analysis_id, requirement_id NULL, category, status, reason_code)`. requirement_id is null when the posting is silent, such as unmentioned work authorization.
- `corrections(id, requirement_id, user_id, previous_value_json, corrected_value_json, reason, created_at)`.
- `application_tracker(id, user_id, posting_id, status, note, updated_at)`. This is manually updated only; the system never applies or marks submitted automatically.
- Optional `outbox_events(id, job_id, payload_json, sent_at, retry_count)` only if SQS adapter goes live.

Indexes: unique indexes above; postings(owner_id, created_at DESC), analysis_jobs(status, next_attempt_at), tracker(user_id, status), requirements(analysis_id, category), decisions(analysis_id, status). Inspect query plans before adding more. Use pagination; enforce user ownership in every API, not just the UI.

## 6. API contract (version 1)

All requests JSON; secure HTTPS in deployment; consistent errors with a request ID and machine-readable code. Validate body, authentication and ownership. Use reasonable rate limits on analyze requests because LLM calls cost money.

- POST /api/v1/profiles : create a profile; validate graduation date.
- GET/PATCH /api/v1/profiles/{id} : read or update own profile, bump version.
- POST /api/v1/postings : paste source text + URL; return posting/version IDs and duplicate status.
- GET /api/v1/postings?status=&family=&page=&size= : authorized, paginated list.
- GET /api/v1/postings/{id} : detail plus version metadata.
- POST /api/v1/postings/{id}/analyses : profileId, profileVersion, extractor choice; return HTTP 202 and job ID. Idempotency key = posting version + profile snapshot + extractor version + rule version (re-evaluations add the correction ID).
- GET /api/v1/jobs/{id} : status and progress, plus analysis ID when ready.
- GET /api/v1/analyses/{id} : immutable results for one revision.
- GET /api/v1/analyses/{id}/evidence : source spans and rule explanations.
- POST /api/v1/analyses/{id}/corrections : corrected value, reason, matching evidence; returns HTTP 202 and a re-evaluation job ID.
- PATCH /api/v1/postings/{id}/tracker : update manual application stage.
- GET /api/v1/dashboard : aggregates for current user.
- GET /health/live, /health/ready : minimal health status; no secrets or sensitive info.
- /metrics restricted to admin/monitoring, not public.

Worker contract: jobId, postingVersionId, relevant configuration version. Read source from database, process baseline/LLM, persist results atomically with completed job status. Each claim sets a new lease_token; the final write succeeds only if the token still matches, so a worker whose lease expired cannot overwrite a newer attempt. Retry transient failures using bounded backoff; invalid source or invalid evidence goes to NEEDS_REVIEW. Duplicate delivery must not duplicate results. Log only IDs, timings and error class; no source text or profile in logs.

## 7. Repository structure

```
shortlist/
  api/                         # Java Spring Boot
    src/main/java/.../controller service domain repository security
    src/main/resources/db/migration/
    src/test/
  worker/                      # Python
    shortlist_worker/
      contracts.py
      extraction/baseline.py
      extraction/llm.py
      evidence.py
      rules.py
      queue.py
      jobs.py
      metrics.py
    tests/
  web/                         # React/TypeScript
    src/pages/
    src/components/
    src/api/
    src/types/
    e2e/
  fixtures/                    # synthetic and licensed fixtures; no private profiles
  evaluation/
    README.md
    label_schema.json
    evaluate.py
    results/                   # aggregate metrics; no unauthorized full listings
  infra/                       # Dockerfiles, compose, AWS configuration when real
  scripts/                     # seed, benchmark, local start
  docs/architecture.md
  docs/decisions/
  docs/threat-model.md
  docs/api-contract.md
  .github/workflows/ci.yml
  README.md
  .env.example                 # names only; no credentials
```

## 8. Evaluation and benchmarks (targets, not achieved)

The research audit of 100 postings is a source list, not a labeled evaluation dataset. Create ground truth manually, using publicly visible text in a private working dataset where permitted. Public repo should include synthetic fixtures, source URLs and aggregate metrics, not an archive of complete employer descriptions or actual applicant info. Split labeled data before tuning: aim 60 development postings / 40 held-out postings, or 30/20 if 100 labels are too much within the schedule. Avoid duplicates/near-identical job templates across splits. Label required vs preferred, dates, grad range and immigration wording; require exact source evidence spans.

Test baseline versus LLM challenger with the same held-out set. Record model version, prompt hash, time, cost and seed/config if available. Report field-level precision, recall, F1, exact evidence verification rate, unknown/abstention rate, and false decisions. Do not tune on held-out examples. Aim F1 >= 0.85 for core fields, but report the actual result even if worse. Aim zero false-positive eligibility on explicit mismatches; report the denominator, not a universal safety claim. Include a few adversarial cases: conflicting dates, unknown CPT, misleading title, prompt injection in pasted text, and omitted requirements.

Performance targets:
- API POST analysis acknowledgement p95 < 300 ms in local load test, excluding external model time.
- Paginated GET list p95 < 250 ms on seeded 10,000 synthetic posting rows, record query plan before/after index.
- 10 concurrent analysis jobs initially; measure completions/minute and queued latency under fixed conditions. Separate rules-only latency from network/model latency.
- Crash one worker while jobs are in flight; demonstrate restart/retry with no duplicate completed results. Test deliberate API timeout and invalid LLM response.
- Run 40+ meaningful automated tests across Java, Python, browser and security boundaries; report actual count and pass/fail. Aim green CI on clean checkout.
- Collect 3–5 voluntary peer usability sessions if available; record anonymized feedback and one improvement. Never claim users if no one used it.

Record processor/RAM, OS, DB version, concurrency, seed and dataset size with every benchmark. Limit load tests to local or authorized resources. A realistic benchmark is more useful than a huge invented number.

## 9. Security and cost

Use Spring Security with a documented session or JWT approach, established password hashing if needed, least-privilege access and API ownership checks. Secure cookies or appropriate auth headers; enforce CORS allowlist, CSRF protections for cookie sessions, validation, rate limits, parameterized queries, secure environment variables, no secrets committed. Keep service roles scoped to their resources. Test that one user cannot read, modify or retrieve another user's job or profile, and that a guest cannot use paid operations without limits. Add dependency scanning and clear data deletion policy for demo. No production compliance claim.

Deploy only after it works locally. Use a small, budget-conscious AWS deployment with Docker or an appropriate managed option you can actually afford; verify current pricing and account credits before deploying. A billing alert is NOT a hard cap. Explicitly stop/delete unused infrastructure and queue resources; use short log retention and limit LLM tokens. If no AWS access or spending approved, ship local demo and architecture first; add AWS to resume only after an actual deployment. Do not buy services or publish credentials.

## 10. 12-day build plan (real, small commits)

**Core (must finish):** baseline extractor, database queue, rules, evidence view, corrections, auth/ownership checks, tests, CI, local Docker Compose.
**Stretch (only after core passes):** LLM challenger (day 7), AWS deployment and SQS (day 11), the full 100-label set. Start with 30 development / 20 held-out labels.

1. Problem contract, 8–12 hand-labeled public/synthetic examples, UI sketches, schema, decisions log. Initialize local Git only if user wants. Write the first eligibility unit tests.
2. Spring Boot scaffold, Flyway schema, Postgres Docker Compose, health checks.
3. Implement authenticated profile/posting CRUD, ownership checks, deduplication and transactional inserts. JUnit/Testcontainers tests.
4. Worker contracts and deterministic extraction baseline; evaluate first examples. Build evidence-span validation and edge-case fixtures.
5. Async job claim/lease/retry, idempotency and atomic results, polling endpoint. Simulate worker crash. Document concurrency choice.
6. React dashboard and detail/evidence view, API client, loading/error/unknown states. Keyboard navigation.
7. LLM extraction challenger using strict schema and source evidence; protect against untrusted text, error cases and model refusal. Keep rules as final evaluator.
8. Versioned profile evaluation and manual corrections; tracker; analytics using SQL.
9. Integration and browser tests. Add GitHub Actions for clean builds, migrations, lint, tests and dependency checks. Review PRs with a peer if possible.
10. Benchmarks: seed 10k rows, load tests, EXPLAIN before/after index, worker throughput/retry. Run held-out evaluation, report real failures.
11. AWS deployment if affordable/authorized. Add SQS only if the core queue is stable and the real AWS integration is in scope; otherwise defer. Health checks/logging, IAM and cleanup notes.
12. Demo video (60–90 seconds), peer feedback, README architecture, decision tradeoffs, benchmark table, troubleshooting, release candidate. Confirm all claims from tests and commit actual accomplishments.

Push actual coherent changes as small stages, never fake activity or stagger for appearances. Dave must approve each external push. Claude should stop after each milestone, ask Dave to predict a test or explain the design, and let him make real decisions; do not generate a giant codebase without understanding or user review.

## 11. What the resume could say after implementation

Do NOT paste these until the underlying work and numbers are verified. No ATS guarantee.

**Shortlist: AI-Powered Document Intelligence Platform | Java, Spring Boot, React, TypeScript, PostgreSQL, Python, AWS**
- Designed and deployed [actual architecture] with a Spring Boot REST API, React dashboard and PostgreSQL, processing [N] job descriptions via asynchronous Python workers with [measured throughput] and [p95 API latency].
- Implemented evidence-grounded LLM extraction and deterministic eligibility rules; achieved [F1] on [N] held-out postings, with [X/Y] explicit eligibility mismatches correctly identified.
- Built idempotent ingestion, retry/recovery and role-based access; automated [N] unit/integration/end-to-end tests in GitHub Actions and benchmarked [before/after metric] using indexed SQL queries.

Tailor which two bullets appear per job. Do not claim actual production users, Kubernetes, SQS, AWS, benchmarks, authentication or CI/CD until verified. Keep TraceRelay and Vector Search on software resumes; for embedded roles keep hardware/SwarmPilot. This project is the missing web/cloud/SQL/Java evidence rather than a replacement for all prior projects.

## 12. Interview questions Dave must be able to answer

- Why did you choose Java for the API and Python for the worker? Explain isolation, team technology fit and cost, not buzzwords.
- What does at-least-once delivery mean? Explain idempotency key, crash window, lease and retry.
- Why did your database index improve the result? Walk through the query and EXPLAIN plan, selectivity and write overhead.
- How do you know the LLM isn't making up a graduation condition? Show the exact source-span validation and UNKNOWN handling.
- How is a user prevented from accessing another user's data? Explain the auth boundary, ownership check and integration test.
- What did the baseline do better? Explain one real error, how you evaluated the model, and which decisions were deterministic.
- What would break with 100x workload? Describe measured bottlenecks before proposing scale-out or caches.
- What did a peer find confusing? Show the before/after UI or admit no peer test was completed.
- Give a 60-second overview: real user problem, component boundaries, one engineering tradeoff, measured result, one honest limitation.

## 13. Definition of done

A reviewer can open the live demo or run one documented Docker Compose command locally; use a seeded demo profile; paste a synthetic/public job requirement; receive an evidence-backed result; see the explicit unknowns; correct one field; observe persistent revisions; and reproduce an evaluation and test run. All public GitHub claims must be linked to documented measurements. A working reliable product with genuine tests beats a sprawling repo of disconnected frameworks.

