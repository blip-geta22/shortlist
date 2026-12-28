"""Deterministic eligibility rules. No model calls, no clock, no I/O."""
from .contracts import (Authorization as Auth, Decision, Degree, Eligibility,
                        Profile, Requirement, Result, Status)
from .evidence import is_verified

RULE_VERSION = "1"
DEGREE_ORDER = list(Degree)
HARD = {"GRADUATION", "DEGREE", "FIELD", "GPA", "CITIZENSHIP", "SPONSORSHIP", "CPT"}
NO_STATUS_NEEDED = {Auth.US_CITIZEN, Auth.PERMANENT_RESIDENT}


def _check(p: Profile, r: Requirement) -> tuple[Status, str]:
    v = r.value
    match r.category:
        case "GRADUATION":
            g = p.graduation_month
            if (v.earliest and g < v.earliest) or (v.latest and g > v.latest):
                return Status.DOES_NOT_MEET, "GRAD_OUTSIDE_RANGE"
            return Status.MEETS, "GRAD_IN_RANGE"
        case "DEGREE":
            ok = DEGREE_ORDER.index(p.degree_level) >= DEGREE_ORDER.index(Degree(v))
            return (Status.MEETS, "DEGREE_MET") if ok else (Status.DOES_NOT_MEET, "DEGREE_BELOW_MINIMUM")
        case "FIELD":
            if p.fields & set(v):
                return Status.MEETS, "FIELD_LISTED"
            # "or related field" is common, so a miss is not a proven mismatch.
            return Status.UNKNOWN, "FIELD_NOT_LISTED"
        case "GPA":
            return Status.UNKNOWN, "GPA_NOT_IN_PROFILE"
        case "CITIZENSHIP":
            if p.authorization == Auth.UNSPECIFIED:
                return Status.UNKNOWN, "AUTHORIZATION_UNSPECIFIED"
            allowed = {Auth.US_CITIZEN} if v == "US_CITIZEN" else NO_STATUS_NEEDED
            if p.authorization in allowed:
                return Status.MEETS, "CITIZENSHIP_MET"
            if v == "US_PERSON" and p.authorization == Auth.OTHER:
                return Status.UNKNOWN, "US_PERSON_STATUS_UNCLEAR"
            return Status.DOES_NOT_MEET, "CITIZENSHIP_RESTRICTED"
        case "SPONSORSHIP":
            if p.authorization in NO_STATUS_NEEDED:
                return Status.NOT_APPLICABLE, "SPONSORSHIP_NOT_NEEDED"
            # "No sponsorship" may or may not rule out CPT. Ask, don't guess.
            return Status.UNKNOWN, "NO_SPONSORSHIP_EFFECT_UNCLEAR"
        case "CPT":
            if p.authorization in NO_STATUS_NEEDED:
                return Status.NOT_APPLICABLE, "CPT_NOT_NEEDED"
            if p.authorization != Auth.F1:
                return Status.UNKNOWN, "AUTHORIZATION_NOT_COVERED"
            if v == "NOT_ACCEPTED":
                return Status.DOES_NOT_MEET, "CPT_NOT_ACCEPTED"
            return Status.UNKNOWN, "CPT_NEEDS_SCHOOL_APPROVAL"
    raise ValueError(f"no rule for {r.category}")


def evaluate(profile: Profile, requirements: list[Requirement], source: str) -> Result:
    decisions: list[Decision] = []
    matched = {"REQUIRED": 0, "PREFERRED": 0}
    total = {"REQUIRED": 0, "PREFERRED": 0}
    values: dict[tuple, list] = {}
    for r in requirements:
        if r.category != "SKILL" and is_verified(source, r):
            values.setdefault((r.category, r.priority), []).append(r.value)
    conflicts = {k for k, v in values.items() if any(x != v[0] for x in v)}
    seen_skills = set()

    for i, r in enumerate(requirements):
        if not is_verified(source, r):
            status, reason = Status.UNKNOWN, "EVIDENCE_NOT_VERIFIED"
        elif r.category == "SKILL":
            have = r.value in profile.skills
            status = Status.MEETS if have else Status.DOES_NOT_MEET
            reason = "SKILL_LISTED" if have else "SKILL_NOT_LISTED"
        elif (r.category, r.priority) in conflicts:
            status, reason = Status.UNKNOWN, "CONFLICTING_STATEMENTS"
        else:
            status, reason = _check(profile, r)
        if r.category == "SKILL" and reason != "EVIDENCE_NOT_VERIFIED" and r.value not in seen_skills:
            seen_skills.add(r.value)
            total[r.priority] += 1
            matched[r.priority] += status == Status.MEETS
        decisions.append(Decision(category=r.category, priority=r.priority, status=status,
                                  reason_code=reason, requirement_index=i))

    # A posting that says nothing about authorization is never an automatic pass.
    if (profile.authorization not in NO_STATUS_NEEDED
            and not any(r.category in {"CPT", "CITIZENSHIP"} for r in requirements)):
        decisions.append(Decision(category="CPT", priority="REQUIRED", status=Status.UNKNOWN,
                                  reason_code="CPT_NOT_MENTIONED"))

    hard = [d for d in decisions if d.category in HARD and d.priority == "REQUIRED"]
    if any(d.status == Status.DOES_NOT_MEET for d in hard):
        outcome = Eligibility.NOT_A_MATCH_ON_STATED_RULES
    elif (any(d.status == Status.UNKNOWN for d in hard)
          or not any(r.category in HARD and r.priority == "REQUIRED" for r in requirements)):
        outcome = Eligibility.NEEDS_REVIEW
    else:
        outcome = Eligibility.MEETS_STATED_RULES
    return Result(eligibility=outcome, decisions=decisions, skills_matched=matched,
                  skills_total=total, rule_version=RULE_VERSION)
