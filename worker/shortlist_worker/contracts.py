from datetime import date
from enum import StrEnum
from typing import Literal

from pydantic import BaseModel, ConfigDict, Field, model_validator

YearMonth = str  # "YYYY-MM", validated by MONTH
MONTH = r"^\d{4}-(0[1-9]|1[0-2])$"


class Frozen(BaseModel):
    model_config = ConfigDict(frozen=True, extra="forbid")


class Degree(StrEnum):
    ASSOCIATE = "ASSOCIATE"
    BACHELOR = "BACHELOR"
    MASTER = "MASTER"
    PHD = "PHD"


class Authorization(StrEnum):
    US_CITIZEN = "US_CITIZEN"
    PERMANENT_RESIDENT = "PERMANENT_RESIDENT"
    F1 = "F1"
    OTHER = "OTHER"
    UNSPECIFIED = "UNSPECIFIED"


class Status(StrEnum):
    MEETS = "MEETS"
    DOES_NOT_MEET = "DOES_NOT_MEET"
    UNKNOWN = "UNKNOWN"
    NOT_APPLICABLE = "NOT_APPLICABLE"


class Eligibility(StrEnum):
    NOT_A_MATCH_ON_STATED_RULES = "NOT_A_MATCH_ON_STATED_RULES"
    NEEDS_REVIEW = "NEEDS_REVIEW"
    MEETS_STATED_RULES = "MEETS_STATED_RULES"


class Profile(Frozen):
    graduation_month: YearMonth = Field(pattern=MONTH)
    degree_level: Degree
    fields: frozenset[str] = frozenset()
    skills: frozenset[str] = frozenset()
    authorization: Authorization = Authorization.UNSPECIFIED


Category = Literal[
    "GRADUATION", "DEGREE", "FIELD", "GPA",
    "CITIZENSHIP", "SPONSORSHIP", "CPT", "SKILL",
]


class GradRange(Frozen):
    earliest: YearMonth | None = Field(default=None, pattern=MONTH)
    latest: YearMonth | None = Field(default=None, pattern=MONTH)

    @model_validator(mode="after")
    def ordered(self):
        if not (self.earliest or self.latest):
            raise ValueError("a graduation range needs at least one bound")
        if self.earliest and self.latest and self.earliest > self.latest:
            raise ValueError("earliest is after latest")
        return self


class Requirement(Frozen):
    category: Category
    priority: Literal["REQUIRED", "PREFERRED"] = "REQUIRED"
    # GRADUATION: GradRange. DEGREE: minimum Degree. FIELD: list of accepted fields.
    # GPA: number. CITIZENSHIP: "US_CITIZEN" or "US_PERSON". SPONSORSHIP: "NOT_OFFERED".
    # CPT: "ACCEPTED" or "NOT_ACCEPTED". SKILL: skill key.
    value: GradRange | float | str | list[str]
    evidence: str = Field(min_length=1)
    start: int = Field(ge=0)
    end: int = Field(gt=0)


class Decision(Frozen):
    category: Category
    priority: str
    status: Status
    reason_code: str
    requirement_index: int | None = None


class Result(Frozen):
    eligibility: Eligibility
    decisions: list[Decision]
    skills_matched: dict[str, int]
    skills_total: dict[str, int]
    rule_version: str
