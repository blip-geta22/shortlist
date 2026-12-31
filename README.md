# Shortlist

Evidence-backed requirement checks for job postings. Paste a posting and
Shortlist extracts its stated requirements (graduation window, degree, GPA,
citizenship, sponsorship, CPT, skills) with the exact source text behind each
one, then checks them against your profile. Anything a posting does not state
stays **unknown**, never a pass. Skill coverage is reported as transparent
matched/total counts, with no likelihood score.

## Architecture

- `api/` — Spring Boot 3.3 / Java 21 REST API. PostgreSQL via Flyway
  migrations, HTTP Basic auth with BCrypt password hashes, owner-scoped
  queries (another user's records read as 404), immutable profile snapshots
  and analysis revisions.
- `worker/` — Python worker with no public HTTP endpoint. It claims analysis
  jobs from a Postgres queue (`FOR UPDATE SKIP LOCKED`, lease token per
  claim, bounded exponential backoff), runs deterministic pattern extraction
  where every requirement carries its evidence span, and writes results in
  one transaction guarded by the lease.
- `web/` — React 18 + TypeScript dashboard (Vite). Evidence highlighting in
  the source text, explicit unknown cards, keyboard navigation between
  requirement cards, and a manual application tracker. The system never
  marks anything applied automatically.

## Run the seeded demo

Requires Docker with Compose. From the repository root:

    docker compose up --build

That starts PostgreSQL, the API on http://localhost:8080, and the worker.
Compose enables the synthetic demo seed (`SHORTLIST_DEMO_SEED=true`), which
creates one invented demo account with a profile and three synthetic
postings, queued for analysis. Seeding is idempotent, so restarts do not
duplicate it. The demo login is:

- Email: `demo@shortlist.example`
- Password: `demo-password-123`

All demo data is synthetic: the companies, postings, and profile are made
up, and the seed is off by default outside Compose.

Then start the dashboard in a second terminal:

    cd web
    npm install
    npm run dev

Open http://localhost:5173 and sign in with the demo login. The dev server
proxies `/api` to the API on port 8080.

## Run pieces separately

Worker only (against a database the API has migrated):

    cd worker
    pip install -e .
    DATABASE_URL=postgresql://shortlist:<db-password>@localhost:5432/shortlist \
      python -m shortlist_worker

Use the same database password as `POSTGRES_PASSWORD` in
`docker-compose.yml` (or your own PostgreSQL credentials).

API only (needs PostgreSQL; see `api/src/main/resources/application.yml`
for the `SPRING_DATASOURCE_*` overrides):

    cd api
    mvn spring-boot:run

## Tests

    cd api && mvn test          # JUnit/MockMvc; the Testcontainers
                                # PostgreSQL migration test needs Docker
                                # and skips itself without it
    cd worker && pip install -e ".[test]" && pytest
    cd web && npm run build && npm run test:e2e   # Playwright smoke test

See `docs/` for the build spec, problem contract, UI sketches, and open
rule choices.
