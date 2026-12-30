import uuid

from shortlist_worker.queue import (
    MAX_ATTEMPTS, ClaimedJob, _load_corrected_requirements, backoff_seconds,
    claim_next, complete, fail, idempotency_key,
)
from shortlist_worker.contracts import (
    Authorization, Degree, Profile,
)
from shortlist_worker.evidence import normalize
from shortlist_worker.extraction import extract
from shortlist_worker.rules import evaluate


class FakeCursor:
    def __init__(self, conn):
        self.conn = conn
        self.rowcount = 1

    def __enter__(self):
        return self

    def __exit__(self, *exc):
        return False

    def execute(self, sql, params=None):
        self.conn.statements.append((sql, params))
        self.rowcount = self.conn.rowcounts.pop(0) if self.conn.rowcounts else 1

    def fetchone(self):
        return self.conn.fetchone_queue.pop(0) if self.conn.fetchone_queue else None

    def fetchall(self):
        return self.conn.fetchall_queue.pop(0) if self.conn.fetchall_queue else []


class FakeConn:
    def __init__(self, fetchone_queue=None, rowcounts=None, fetchall_queue=None):
        self.statements = []
        self.fetchone_queue = fetchone_queue or []
        self.fetchall_queue = fetchall_queue or []
        self.rowcounts = rowcounts or []
        self.commits = 0
        self.rollbacks = 0

    def cursor(self):
        return FakeCursor(self)

    def commit(self):
        self.commits += 1

    def rollback(self):
        self.rollbacks += 1


def make_job(attempt=1):
    return ClaimedJob(id=uuid.uuid4(), kind="EXTRACT",
                      posting_version_id=uuid.uuid4(),
                      profile_snapshot_id=uuid.uuid4(),
                      parent_analysis_id=None, correction_id=None,
                      attempt_count=attempt, lease_token=uuid.uuid4())


def test_backoff_is_bounded():
    assert backoff_seconds(1) == 30
    assert backoff_seconds(2) == 60
    assert backoff_seconds(20) == 900


def test_idempotency_key_includes_versions_and_correction():
    a, b = uuid.uuid4(), uuid.uuid4()
    key = idempotency_key(a, b)
    assert str(a) in key and str(b) in key and "baseline-1" in key
    assert idempotency_key(a, b, correction_id=uuid.uuid4()) != key


def test_claim_uses_skip_locked_and_lease():
    row = (uuid.uuid4(), "EXTRACT", uuid.uuid4(), uuid.uuid4(), None, None, 1)
    conn = FakeConn(fetchone_queue=[row])
    job = claim_next(conn)
    assert job is not None and job.attempt_count == 1
    sql = conn.statements[0][0]
    assert "FOR UPDATE SKIP LOCKED" in sql
    assert "lease_token" in sql
    assert conn.commits == 1


def test_claim_idle_when_queue_empty():
    conn = FakeConn(fetchone_queue=[None])
    assert claim_next(conn) is None


def test_complete_writes_atomically_when_lease_matches():
    text = "Graduating December 2027 to June 2029. Python required."
    source = normalize(text)
    reqs = extract(text)
    profile = Profile(graduation_month="2030-05", degree_level=Degree.BACHELOR,
                      skills=frozenset({"python"}), authorization=Authorization.F1)
    result = evaluate(profile, reqs, source)
    conn = FakeConn(fetchone_queue=[(1,)], rowcounts=[1])
    assert complete(conn, make_job(), reqs, result) is True
    sqls = " ".join(s for s, _ in conn.statements)
    assert "INSERT INTO analyses" in sqls
    assert "INSERT INTO requirements" in sqls
    assert "INSERT INTO decisions" in sqls
    assert conn.commits == 1 and conn.rollbacks == 0


def test_complete_discards_result_when_lease_lost():
    conn = FakeConn(rowcounts=[0])
    profile = Profile(graduation_month="2030-05", degree_level=Degree.BACHELOR,
                      authorization=Authorization.F1)
    result = evaluate(profile, [], "")
    assert complete(conn, make_job(), [], result) is False
    assert conn.rollbacks == 1
    assert not any("INSERT INTO analyses" in s for s, _ in conn.statements)


def test_fail_retries_then_exhausts():
    conn = FakeConn()
    assert fail(conn, make_job(attempt=1), "TimeoutError") == "QUEUED"
    assert "next_attempt_at" in conn.statements[0][0]
    conn2 = FakeConn()
    assert fail(conn2, make_job(attempt=MAX_ATTEMPTS), "TimeoutError") == "FAILED"


def test_reevaluate_copies_parent_requirements_with_correction():
    parent_id, correction_id = uuid.uuid4(), uuid.uuid4()
    token = uuid.uuid4()
    grad_req, skill_req = uuid.uuid4(), uuid.uuid4()
    job = ClaimedJob(id=uuid.uuid4(), kind="REEVALUATE",
                     posting_version_id=uuid.uuid4(),
                     profile_snapshot_id=uuid.uuid4(),
                     parent_analysis_id=parent_id, correction_id=correction_id,
                     attempt_count=1, lease_token=token)
    conn = FakeConn(
        fetchone_queue=[(grad_req, '{"earliest": "2027-12", "latest": "2030-06"}')],
        fetchall_queue=[[
            (grad_req, "GRADUATION", '{"earliest": "2027-12", "latest": "2029-06"}',
             "REQUIRED", "Graduating December 2027 to June 2029.", 0, 38),
            (skill_req, "SKILL", '"python"', "REQUIRED", "Python required.", 39, 55),
        ]])
    requirements = _load_corrected_requirements(conn, job)
    assert len(requirements) == 2
    assert requirements[0].value.latest == "2030-06"
    assert requirements[1].value == "python"
    assert requirements[0].evidence.startswith("Graduating")
