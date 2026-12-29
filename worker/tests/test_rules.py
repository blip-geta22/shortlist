import json
from pathlib import Path

import pytest
from pydantic import ValidationError

from shortlist_worker.contracts import GradRange, Profile, Requirement
from shortlist_worker.evidence import is_verified, normalize
from shortlist_worker.rules import evaluate

DATA = json.loads((Path(__file__).parents[2] / "fixtures/eligibility_examples.json").read_text())


def profile(name="senior", **changes):
    return Profile(**{**DATA["profiles"][name], **changes})


def req(source, category, quote, value, priority="REQUIRED"):
    start = source.index(quote)
    return Requirement(category=category, value=value, evidence=quote, priority=priority,
                       start=start, end=start + len(quote))


@pytest.mark.parametrize("ex", DATA["examples"], ids=lambda e: e["id"])
def test_labeled_example(ex):
    reqs = [Requirement(**r) for r in ex["requirements"]]
    assert all(is_verified(ex["source_text"], r) for r in reqs)
    assert evaluate(profile(ex["profile"]), reqs, ex["source_text"]).eligibility == ex["expected"]


@pytest.mark.parametrize("month,status", [
    ("2027-11", "DOES_NOT_MEET"), ("2027-12", "MEETS"),
    ("2029-06", "MEETS"), ("2029-07", "DOES_NOT_MEET"),
])
def test_graduation_bounds_are_inclusive(month, status):
    s = "window"
    r = req(s, "GRADUATION", s, {"earliest": "2027-12", "latest": "2029-06"})
    assert evaluate(profile(graduation_month=month), [r], s).decisions[0].status == status


def test_fabricated_evidence_cannot_exclude_anyone():
    r = Requirement(category="CITIZENSHIP", value="US_CITIZEN", evidence="citizens only", start=0, end=13)
    result = evaluate(profile("student"), [r], "Anyone may apply.")
    assert result.eligibility == "NEEDS_REVIEW"
    assert result.decisions[0].reason_code == "EVIDENCE_NOT_VERIFIED"


def test_skill_gaps_are_reported_but_do_not_exclude():
    s = "Bachelor's. Python. Go."
    reqs = [req(s, "DEGREE", "Bachelor's", "BACHELOR"), req(s, "SKILL", "Python", "python"),
            req(s, "SKILL", "Go", "go")]
    result = evaluate(profile(), reqs, s)
    assert result.eligibility == "MEETS_STATED_RULES"
    assert (result.skills_matched["REQUIRED"], result.skills_total["REQUIRED"]) == (1, 2)


def test_mismatch_outranks_unknown():
    s = "3.5 GPA. Master's."
    reqs = [req(s, "GPA", "3.5 GPA", 3.5), req(s, "DEGREE", "Master's", "MASTER")]
    assert evaluate(profile(), reqs, s).eligibility == "NOT_A_MATCH_ON_STATED_RULES"


def test_offsets_count_code_points():
    s = normalize("  🚀 Join us\r\nPython  ")
    assert is_verified(s, req(s, "SKILL", "Python", "python"))


@pytest.mark.parametrize("bad", [{}, {"earliest": "2029-01", "latest": "2028-01"}, {"latest": "2028-13"}])
def test_bad_ranges_are_rejected(bad):
    with pytest.raises(ValidationError):
        GradRange(**bad)
