"""Postgres-backed analysis queue.

Claim is atomic with FOR UPDATE SKIP LOCKED and sets a fresh lease token.
The final write only succeeds while the lease token still matches, so a
worker whose lease expired cannot overwrite a newer attempt. Duplicate
delivery cannot duplicate results because analyses.job_id is unique and
completion is guarded by the lease check in one transaction.
"""

import json
import uuid
from dataclasses import dataclass

from .contracts import Profile, Requirement, Result
from .evidence import normalize
from .extraction import EXTRACTOR_VERSION, extract
from .rules import RULE_VERSION, evaluate

MAX_ATTEMPTS = 5
LEASE_SECONDS = 300


def backoff_seconds(attempt_count: int) -> int:
    """Bounded exponential backoff for transient failures."""
    return min(30 * (2 ** max(attempt_count - 1, 0)), 900)


def idempotency_key(posting_version_id, profile_snapshot_id,
                    extractor_version=EXTRACTOR_VERSION, rule_version=RULE_VERSION,
                    correction_id=None) -> str:
    parts = [str(posting_version_id), str(profile_snapshot_id),
             extractor_version, rule_version]
    if correction_id is not None:
        parts.append(str(correction_id))
    return ":".join(parts)


@dataclass
class ClaimedJob:
    id: uuid.UUID
    kind: str
    posting_version_id: uuid.UUID
    profile_snapshot_id: uuid.UUID
    parent_analysis_id: uuid.UUID | None
    correction_id: uuid.UUID | None
    attempt_count: int
    lease_token: uuid.UUID


CLAIM_SQL = """
UPDATE analysis_jobs SET status = 'RUNNING', attempt_count = attempt_count + 1,
    lease_token = %s, lease_until = now() + (%s || ' seconds')::interval
WHERE id = (
    SELECT id FROM analysis_jobs
    WHERE status = 'QUEUED' AND next_attempt_at <= now()
    ORDER BY created_at
    FOR UPDATE SKIP LOCKED
    LIMIT 1
)
RETURNING id, kind, posting_version_id, profile_snapshot_id,
          parent_analysis_id, correction_id, attempt_count
"""


def claim_next(conn) -> ClaimedJob | None:
    lease_token = uuid.uuid4()
    with conn.cursor() as cur:
        cur.execute(CLAIM_SQL, (lease_token, str(LEASE_SECONDS)))
        row = cur.fetchone()
    conn.commit()
    if row is None:
        return None
    return ClaimedJob(id=row[0], kind=row[1], posting_version_id=row[2],
                      profile_snapshot_id=row[3], parent_analysis_id=row[4],
                      correction_id=row[5], attempt_count=row[6],
                      lease_token=lease_token)


def _load_inputs(conn, job: ClaimedJob) -> tuple[str, Profile]:
    with conn.cursor() as cur:
        cur.execute("SELECT source_text FROM posting_versions WHERE id = %s",
                    (job.posting_version_id,))
        source_text = cur.fetchone()[0]
        cur.execute(
            "SELECT graduation_month, degree_level, fields_json, authorization_category "
            "FROM profile_snapshots WHERE id = %s", (job.profile_snapshot_id,))
        grad, degree, fields, authorization = cur.fetchone()
        cur.execute("SELECT skill_key FROM profile_snapshot_skills WHERE snapshot_id = %s",
                    (job.profile_snapshot_id,))
        skills = frozenset(r[0] for r in cur.fetchall())
    if isinstance(fields, str):
        fields = json.loads(fields)
    profile = Profile(graduation_month=grad, degree_level=degree,
                      fields=frozenset(fields), skills=skills,
                      authorization=authorization)
    return source_text, profile


def _requirement_value_json(req: Requirement) -> str:
    value = req.value
    if hasattr(value, "model_dump"):
        value = value.model_dump()
    return json.dumps(value)


def complete(conn, job: ClaimedJob, requirements: list[Requirement],
             result: Result) -> bool:
    """Write analysis, requirements, decisions and job completion atomically.

    Returns False when the lease no longer matches, meaning another attempt
    owns the job and this result must be discarded.
    """
    analysis_id = uuid.uuid4()
    with conn.cursor() as cur:
        cur.execute(
            "UPDATE analysis_jobs SET status = 'SUCCEEDED', finished_at = now(), "
            "lease_token = NULL, lease_until = NULL "
            "WHERE id = %s AND lease_token = %s AND status = 'RUNNING'",
            (job.id, job.lease_token))
        if cur.rowcount == 0:
            conn.rollback()
            return False
        cur.execute(
            "SELECT COALESCE(MAX(revision_no), 0) + 1 FROM analyses "
            "WHERE posting_version_id = %s AND profile_snapshot_id = %s",
            (job.posting_version_id, job.profile_snapshot_id))
        revision_no = cur.fetchone()[0]
        cur.execute(
            "INSERT INTO analyses (id, job_id, posting_version_id, profile_snapshot_id, "
            "parent_analysis_id, revision_no, extractor_version, rule_version, eligibility_result) "
            "VALUES (%s, %s, %s, %s, %s, %s, %s, %s, %s)",
            (analysis_id, job.id, job.posting_version_id, job.profile_snapshot_id,
             job.parent_analysis_id, revision_no, EXTRACTOR_VERSION,
             result.rule_version, result.eligibility.value))
        requirement_ids = []
        for req in requirements:
            rid = uuid.uuid4()
            requirement_ids.append(rid)
            cur.execute(
                "INSERT INTO requirements (id, analysis_id, category, normalized_value_json, "
                "priority, evidence_text, start_offset, end_offset, verification_status) "
                "VALUES (%s, %s, %s, %s::jsonb, %s, %s, %s, %s, 'VERIFIED')",
                (rid, analysis_id, req.category, _requirement_value_json(req),
                 req.priority, req.evidence, req.start, req.end))
        for decision in result.decisions:
            rid = (requirement_ids[decision.requirement_index]
                   if decision.requirement_index is not None else None)
            cur.execute(
                "INSERT INTO decisions (id, analysis_id, requirement_id, category, status, reason_code) "
                "VALUES (%s, %s, %s, %s, %s, %s)",
                (uuid.uuid4(), analysis_id, rid, decision.category,
                 decision.status.value, decision.reason_code))
    conn.commit()
    return True


def fail(conn, job: ClaimedJob, error_code: str) -> str:
    """Retry transient failures with backoff, otherwise mark FAILED."""
    exhausted = job.attempt_count >= MAX_ATTEMPTS
    with conn.cursor() as cur:
        if exhausted:
            cur.execute(
                "UPDATE analysis_jobs SET status = 'FAILED', last_error_code = %s, "
                "finished_at = now(), lease_token = NULL, lease_until = NULL "
                "WHERE id = %s AND lease_token = %s",
                (error_code, job.id, job.lease_token))
        else:
            cur.execute(
                "UPDATE analysis_jobs SET status = 'QUEUED', last_error_code = %s, "
                "next_attempt_at = now() + (%s || ' seconds')::interval, "
                "lease_token = NULL, lease_until = NULL "
                "WHERE id = %s AND lease_token = %s",
                (error_code, str(backoff_seconds(job.attempt_count)),
                 job.id, job.lease_token))
    conn.commit()
    return "FAILED" if exhausted else "QUEUED"


def _load_corrected_requirements(conn, job: ClaimedJob) -> list[Requirement]:
    """REEVALUATE: copy the parent revision's requirements forward with the
    user's corrected value applied to the one corrected requirement. The
    parent revision itself is never modified. Evidence spans are unchanged,
    so a corrected value still has to survive evidence verification."""
    with conn.cursor() as cur:
        cur.execute(
            "SELECT requirement_id, corrected_value_json FROM corrections WHERE id = %s",
            (job.correction_id,))
        corrected_requirement_id, corrected_value = cur.fetchone()
        cur.execute(
            "SELECT id, category, normalized_value_json, priority, evidence_text, "
            "start_offset, end_offset FROM requirements WHERE analysis_id = %s "
            "ORDER BY start_offset, category",
            (job.parent_analysis_id,))
        rows = cur.fetchall()
    if isinstance(corrected_value, str):
        corrected_value = json.loads(corrected_value)
    requirements = []
    for rid, category, value, priority, evidence, start, end in rows:
        if isinstance(value, str):
            value = json.loads(value)
        if rid == corrected_requirement_id:
            value = corrected_value
        requirements.append(Requirement(
            category=category, priority=priority, value=value,
            evidence=evidence, start=start, end=end))
    return requirements


def process_one(conn) -> str:
    """Claim and process one job. Returns the outcome for logging by ID only."""
    job = claim_next(conn)
    if job is None:
        return "IDLE"
    try:
        source_text, profile = _load_inputs(conn, job)
        source = normalize(source_text)
        if job.kind == "REEVALUATE":
            requirements = _load_corrected_requirements(conn, job)
        else:
            requirements = extract(source)
        result = evaluate(profile, requirements, source)
        return "SUCCEEDED" if complete(conn, job, requirements, result) else "LEASE_LOST"
    except Exception as exc:  # log the class only, never source text or profile
        conn.rollback()
        return fail(conn, job, type(exc).__name__)
