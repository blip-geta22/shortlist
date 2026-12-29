CREATE TABLE users (
  id uuid PRIMARY KEY,
  email text NOT NULL UNIQUE,
  password_hash text NOT NULL,
  created_at timestamptz NOT NULL DEFAULT now()
);
CREATE TABLE profiles (
  id uuid PRIMARY KEY,
  user_id uuid NOT NULL REFERENCES users ON DELETE CASCADE,
  current_version int NOT NULL DEFAULT 1
);
CREATE TABLE profile_snapshots (
  id uuid PRIMARY KEY,
  profile_id uuid NOT NULL REFERENCES profiles ON DELETE CASCADE,
  version_no int NOT NULL,
  graduation_month text NOT NULL CHECK (graduation_month ~ '^\d{4}-(0[1-9]|1[0-2])$'),
  degree_level text NOT NULL CHECK (degree_level IN ('ASSOCIATE','BACHELOR','MASTER','PHD')),
  fields_json jsonb NOT NULL DEFAULT '[]',
  authorization_category text NOT NULL
    CHECK (authorization_category IN ('US_CITIZEN','PERMANENT_RESIDENT','F1','OTHER','UNSPECIFIED')),
  created_at timestamptz NOT NULL DEFAULT now(),
  UNIQUE (profile_id, version_no)
);
CREATE TABLE profile_snapshot_skills (
  snapshot_id uuid NOT NULL REFERENCES profile_snapshots ON DELETE CASCADE,
  skill_key text NOT NULL,
  proficiency text,
  source text NOT NULL DEFAULT 'SELF_REPORTED',
  PRIMARY KEY (snapshot_id, skill_key)
);
CREATE TABLE postings (
  id uuid PRIMARY KEY,
  owner_id uuid NOT NULL REFERENCES users ON DELETE CASCADE,
  source_url text NOT NULL,
  title text, company text, job_family text,
  created_at timestamptz NOT NULL DEFAULT now()
);
CREATE TABLE posting_versions (
  id uuid PRIMARY KEY,
  posting_id uuid NOT NULL REFERENCES postings ON DELETE CASCADE,
  normalized_text_hash text NOT NULL,
  source_text text NOT NULL CHECK (length(source_text) BETWEEN 1 AND 50000),
  captured_at timestamptz NOT NULL DEFAULT now(),
  version_no int NOT NULL,
  UNIQUE (posting_id, normalized_text_hash),
  UNIQUE (posting_id, version_no)
);
CREATE TABLE analysis_jobs (
  id uuid PRIMARY KEY,
  kind text NOT NULL CHECK (kind IN ('EXTRACT','REEVALUATE')),
  posting_version_id uuid NOT NULL REFERENCES posting_versions ON DELETE CASCADE,
  profile_snapshot_id uuid NOT NULL REFERENCES profile_snapshots ON DELETE CASCADE,
  parent_analysis_id uuid,
  correction_id uuid,
  extractor_version text NOT NULL,
  rule_version text NOT NULL,
  status text NOT NULL DEFAULT 'QUEUED'
    CHECK (status IN ('QUEUED','RUNNING','SUCCEEDED','FAILED','NEEDS_REVIEW')),
  attempt_count int NOT NULL DEFAULT 0,
  next_attempt_at timestamptz NOT NULL DEFAULT now(),
  lease_token uuid,
  lease_until timestamptz,
  idempotency_key text NOT NULL UNIQUE,
  last_error_code text,
  created_at timestamptz NOT NULL DEFAULT now(),
  finished_at timestamptz,
  CHECK ((kind = 'REEVALUATE') = (parent_analysis_id IS NOT NULL AND correction_id IS NOT NULL))
);
CREATE TABLE analyses (
  id uuid PRIMARY KEY,
  job_id uuid NOT NULL UNIQUE REFERENCES analysis_jobs ON DELETE CASCADE,
  posting_version_id uuid NOT NULL REFERENCES posting_versions ON DELETE CASCADE,
  profile_snapshot_id uuid NOT NULL REFERENCES profile_snapshots ON DELETE CASCADE,
  parent_analysis_id uuid REFERENCES analyses ON DELETE CASCADE,
  revision_no int NOT NULL,
  extractor_version text NOT NULL,
  rule_version text NOT NULL,
  eligibility_result text NOT NULL CHECK (eligibility_result IN
    ('NOT_A_MATCH_ON_STATED_RULES','NEEDS_REVIEW','MEETS_STATED_RULES')),
  created_at timestamptz NOT NULL DEFAULT now(),
  UNIQUE (posting_version_id, profile_snapshot_id, revision_no)
);
CREATE TABLE requirements (
  id uuid PRIMARY KEY,
  analysis_id uuid NOT NULL REFERENCES analyses ON DELETE CASCADE,
  category text NOT NULL,
  normalized_value_json jsonb NOT NULL,
  priority text NOT NULL CHECK (priority IN ('REQUIRED','PREFERRED')),
  evidence_text text NOT NULL,
  start_offset int NOT NULL CHECK (start_offset >= 0),
  end_offset int NOT NULL,
  verification_status text NOT NULL,
  CHECK (end_offset > start_offset)
);
CREATE TABLE decisions (
  id uuid PRIMARY KEY,
  analysis_id uuid NOT NULL REFERENCES analyses ON DELETE CASCADE,
  requirement_id uuid REFERENCES requirements ON DELETE CASCADE,
  category text NOT NULL,
  status text NOT NULL CHECK (status IN ('MEETS','DOES_NOT_MEET','UNKNOWN','NOT_APPLICABLE')),
  reason_code text NOT NULL
);
CREATE TABLE corrections (
  id uuid PRIMARY KEY,
  requirement_id uuid NOT NULL REFERENCES requirements ON DELETE CASCADE,
  user_id uuid NOT NULL REFERENCES users ON DELETE CASCADE,
  previous_value_json jsonb NOT NULL,
  corrected_value_json jsonb NOT NULL,
  reason text NOT NULL,
  created_at timestamptz NOT NULL DEFAULT now()
);
ALTER TABLE analysis_jobs
  ADD FOREIGN KEY (parent_analysis_id) REFERENCES analyses ON DELETE CASCADE,
  ADD FOREIGN KEY (correction_id) REFERENCES corrections ON DELETE CASCADE;
CREATE TABLE application_tracker (
  id uuid PRIMARY KEY,
  user_id uuid NOT NULL REFERENCES users ON DELETE CASCADE,
  posting_id uuid NOT NULL REFERENCES postings ON DELETE CASCADE,
  status text NOT NULL,
  note text,
  updated_at timestamptz NOT NULL DEFAULT now(),
  UNIQUE (user_id, posting_id)
);
CREATE INDEX ON postings (owner_id, created_at DESC);
CREATE INDEX ON analysis_jobs (status, next_attempt_at);
CREATE INDEX ON application_tracker (user_id, status);
CREATE INDEX ON requirements (analysis_id, category);
CREATE INDEX ON decisions (analysis_id, status);
