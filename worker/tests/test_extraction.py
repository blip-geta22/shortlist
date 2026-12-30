from shortlist_worker.evidence import is_verified, normalize
from shortlist_worker.extraction import extract
from shortlist_worker.contracts import Authorization, Degree, Profile
from shortlist_worker.rules import evaluate

POSTING = """Software Engineering Intern, Summer 2027.
Candidates must be graduating December 2027 to June 2029 with a bachelor's degree
in Computer Science. Minimum GPA of 3.5. Experience with Python and Java required.
React experience is preferred. We do not provide visa sponsorship.
F-1 students eligible for CPT are welcome to apply."""


def by_category(reqs, category):
    return [r for r in reqs if r.category == category]


def test_graduation_range_extracted_with_evidence():
    reqs = extract(POSTING)
    grad = by_category(reqs, "GRADUATION")
    assert len(grad) == 1
    assert grad[0].value.earliest == "2027-12"
    assert grad[0].value.latest == "2029-06"
    assert is_verified(normalize(POSTING), grad[0])


def test_degree_gpa_sponsorship_cpt_extracted():
    reqs = extract(POSTING)
    assert by_category(reqs, "DEGREE")[0].value == "BACHELOR"
    assert by_category(reqs, "GPA")[0].value == 3.5
    assert by_category(reqs, "SPONSORSHIP")[0].value == "NOT_OFFERED"
    assert by_category(reqs, "CPT")[0].value == "ACCEPTED"


def test_skills_and_preferred_priority():
    reqs = extract(POSTING)
    skills = {r.value: r.priority for r in by_category(reqs, "SKILL")}
    assert skills["python"] == "REQUIRED"
    assert skills["java"] == "REQUIRED"
    assert skills["react"] == "PREFERRED"
    # JavaScript must not be read out of the word Java, and vice versa.
    assert "javascript" not in skills


def test_every_requirement_evidence_verifies():
    source = normalize(POSTING)
    for req in extract(POSTING):
        assert is_verified(source, req), req


def test_silent_posting_extracts_nothing_hard():
    reqs = extract("Join our team this summer and build things with nice people.")
    hard = [r for r in reqs if r.category != "SKILL"]
    assert hard == []


def test_end_to_end_may_2030_profile_does_not_meet_graduation():
    profile = Profile(graduation_month="2030-05", degree_level=Degree.BACHELOR,
                      fields=frozenset({"computer science"}),
                      skills=frozenset({"python", "java"}),
                      authorization=Authorization.F1)
    source = normalize(POSTING)
    result = evaluate(profile, extract(POSTING), source)
    assert result.eligibility.value == "NOT_A_MATCH_ON_STATED_RULES"
    grad = [d for d in result.decisions if d.category == "GRADUATION"]
    assert grad and grad[0].status.value == "DOES_NOT_MEET"
