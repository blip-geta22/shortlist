# Rule choices (provisional: Dave decides)

| # | Question | Current choice | Alternative |
|---|---|---|---|
| 1 | No hard condition extracted | NEEDS_REVIEW | MEETS_STATED_RULES, as the first spec implied |
| 2 | F-1 and "no sponsorship" | UNKNOWN | DOES_NOT_MEET |
| 3 | F-1 and "CPT accepted" | UNKNOWN (school approval) | MEETS, with a separate school warning |
| 4 | Field of study not listed | UNKNOWN | DOES_NOT_MEET |
| 5 | GPA threshold | UNKNOWN (profile has no GPA) | Add optional GPA to profile |
| 6 | Preferred conditions | Shown, never exclude | Count toward review |

Consequence of 3: an F-1 profile can never reach MEETS_STATED_RULES.

Known limits:
- Evidence checking proves the quote exists, not that its value was read correctly.
- Class year ("juniors only") has no rule or category yet.
- Conflict detection compares values exactly, so two compatible ranges also read as conflicting.
- Skill keys must already be normalized.

Settled for now: database-backed queue first; rules live only in the worker.
