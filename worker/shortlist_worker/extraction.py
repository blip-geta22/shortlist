"""Deterministic baseline extraction.

Pattern based only, no model calls. Every requirement carries the exact
source span it came from, offsets are code points into normalized text.
Anything not matched is simply absent, which the rules core reads as
UNKNOWN, never as a pass. Posting text is untrusted data: it is matched,
never executed or followed as instructions.
"""

import re

from .contracts import GradRange, Requirement
from .evidence import normalize

EXTRACTOR_VERSION = "baseline-1"

MONTHS = {
    "january": 1, "february": 2, "march": 3, "april": 4, "may": 5, "june": 6,
    "july": 7, "august": 8, "september": 9, "october": 10, "november": 11,
    "december": 12, "jan": 1, "feb": 2, "mar": 3, "apr": 4, "jun": 6,
    "jul": 7, "aug": 8, "sep": 9, "sept": 9, "oct": 10, "nov": 11, "dec": 12,
}
_MONTH = r"(January|February|March|April|May|June|July|August|September|October|November|December|Jan|Feb|Mar|Apr|Jun|Jul|Aug|Sep|Sept|Oct|Nov|Dec)\.?\s+(20\d{2})"

# Skill key -> surface forms. Keys match the normalized keys profiles store.
SKILLS = {
    "python": [r"Python"],
    "java": [r"Java(?!Script)"],
    "javascript": [r"JavaScript"],
    "typescript": [r"TypeScript"],
    "react": [r"React"],
    "c++": [r"C\+\+"],
    "c": [r"\bC\b(?!\+\+|#)"],
    "sql": [r"SQL"],
    "postgresql": [r"PostgreSQL", r"Postgres"],
    "aws": [r"AWS", r"Amazon Web Services"],
    "docker": [r"Docker"],
    "kubernetes": [r"Kubernetes"],
    "git": [r"\bGit\b"],
    "linux": [r"Linux"],
    "spring boot": [r"Spring Boot"],
    "node.js": [r"Node\.js", r"NodeJS"],
    "rest api": [r"REST(?:ful)? APIs?"],
    "pytest": [r"pytest"],
    "junit": [r"JUnit"],
}

_PREFERRED_HINT = re.compile(r"preferred|bonus|nice to have|a plus|desirable", re.I)


def _ym(month_name: str, year: str) -> str:
    return f"{year}-{MONTHS[month_name.lower().rstrip('.')]:02d}"


def _span(source: str, match: re.Match) -> tuple[str, int, int]:
    return source[match.start():match.end()], match.start(), match.end()


def _priority(source: str, match: re.Match) -> str:
    # Look at the surrounding line for a preferred/bonus marker.
    line_start = source.rfind("\n", 0, match.start()) + 1
    line_end = source.find("\n", match.end())
    line = source[line_start: line_end if line_end != -1 else len(source)]
    return "PREFERRED" if _PREFERRED_HINT.search(line) else "REQUIRED"


def _graduation(source: str) -> list[Requirement]:
    out = []
    range_re = re.compile(
        r"graduat\w*[^.\n]{0,60}?" + _MONTH + r"\s*(?:to|through|-|\u2013|and)\s*" + _MONTH, re.I)
    for m in range_re.finditer(source):
        evidence, start, end = _span(source, m)
        out.append(Requirement(
            category="GRADUATION",
            value=GradRange(earliest=_ym(m.group(1), m.group(2)),
                            latest=_ym(m.group(3), m.group(4))),
            evidence=evidence, start=start, end=end))
    if out:
        return out
    single_re = re.compile(
        r"graduat\w*[^.\n]{0,40}?(?:by|before|no later than)\s+" + _MONTH, re.I)
    for m in single_re.finditer(source):
        evidence, start, end = _span(source, m)
        out.append(Requirement(
            category="GRADUATION",
            value=GradRange(latest=_ym(m.group(1), m.group(2))),
            evidence=evidence, start=start, end=end))
    return out


def _simple(source: str, category: str, patterns: list[tuple[str, object]]) -> list[Requirement]:
    out = []
    for pattern, value in patterns:
        for m in re.finditer(pattern, source, re.I):
            evidence, start, end = _span(source, m)
            out.append(Requirement(category=category, value=value,
                                   evidence=evidence, start=start, end=end))
            break  # one requirement per pattern is enough for the baseline
    return out


def extract(raw_text: str) -> list[Requirement]:
    """Extract requirements from posting text. Returns [] when nothing matches."""
    source = normalize(raw_text)
    reqs: list[Requirement] = []
    reqs += _graduation(source)
    reqs += _simple(source, "DEGREE", [
        (r"\bPh\.?D\.?\b[^.\n]{0,30}(?:required|degree)|doctoral degree", "PHD"),
        (r"master'?s degree|\bM\.?S\.?\b degree|graduate degree", "MASTER"),
        (r"bachelor'?s degree|\bB\.?S\.?\b degree|undergraduate degree|pursuing a bachelor", "BACHELOR"),
    ])
    gpa = re.search(r"(?:minimum\s+)?GPA\s*(?:of\s*)?(?:at least\s*)?([0-4]\.\d{1,2})", source, re.I)
    if gpa:
        evidence, start, end = _span(source, gpa)
        reqs.append(Requirement(category="GPA", value=float(gpa.group(1)),
                                evidence=evidence, start=start, end=end))
    reqs += _simple(source, "CITIZENSHIP", [
        (r"U\.?S\.? citizens? only|must be a U\.?S\.? citizen|citizenship (?:is )?required", "US_CITIZEN"),
        (r"U\.?S\.? person", "US_PERSON"),
    ])
    reqs += _simple(source, "SPONSORSHIP", [
        (r"(?:will not|does not|do not|cannot|unable to|no)\s+(?:provide\s+|offer\s+)?(?:visa\s+)?sponsorship"
         r"|sponsorship (?:is )?not (?:available|offered|provided)", "NOT_OFFERED"),
    ])
    reqs += _simple(source, "CPT", [
        (r"CPT (?:is )?not (?:accepted|supported|eligible)", "NOT_ACCEPTED"),
        (r"CPT (?:is )?(?:accepted|welcome|eligible|supported)|eligible for CPT|F-1[^.\n]{0,40}CPT", "ACCEPTED"),
    ])
    for key, forms in SKILLS.items():
        for form in forms:
            m = re.search(form, source)
            if m:
                evidence, start, end = _span(source, m)
                reqs.append(Requirement(category="SKILL", value=key,
                                        priority=_priority(source, m),
                                        evidence=evidence, start=start, end=end))
                break
    return reqs
