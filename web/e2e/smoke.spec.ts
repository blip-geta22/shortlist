import { expect, test } from "@playwright/test";

const sourceText =
  "Graduating December 2027 to June 2029. Python required. React preferred.";
const gradEvidence = "Graduating December 2027 to June 2029.";
const pythonEvidence = "Python required.";

test("sign in, profile, analyze, evidence and unknown states render", async ({ page }) => {
  await page.route("**/api/v1/**", async (route) => {
    const url = route.request().url();
    const method = route.request().method();
    const json = (body: unknown, status = 200) =>
      route.fulfill({ status, contentType: "application/json", body: JSON.stringify(body) });
    if (url.endsWith("/dashboard")) {
      return json({ postingCount: 0, analysisCount: 0, eligibilityCounts: {},
        jobStatusCounts: {}, trackerStatusCounts: {}, unknownDecisionCount: 0 });
    }
    if (url.includes("/postings?")) return json({ items: [], totalElements: 0 });
    if (url.endsWith("/profiles") && method === "POST") {
      return json({ id: "profile-1", version: 1, graduationMonth: "2030-05",
        degreeLevel: "BACHELOR", fields: ["Computer Science"],
        authorizationCategory: "F1", skills: [{ skillKey: "python", proficiency: null }] }, 201);
    }
    if (url.endsWith("/postings") && method === "POST") {
      return json({ id: "posting-1", versionNo: 1, duplicate: false }, 201);
    }
    if (url.endsWith("/analyses") && method === "POST") {
      return json({ jobId: "job-1", status: "QUEUED", attemptCount: 0, analysisId: null,
        eligibilityResult: null, duplicate: false,
        createdAt: "2026-12-29T00:00:00Z", finishedAt: null }, 202);
    }
    if (url.endsWith("/jobs/job-1")) {
      return json({ jobId: "job-1", status: "SUCCEEDED", attemptCount: 1,
        analysisId: "analysis-1", eligibilityResult: "NOT_A_MATCH_ON_STATED_RULES",
        duplicate: false, createdAt: "2026-12-29T00:00:00Z",
        finishedAt: "2026-12-29T00:00:05Z" });
    }
    if (url.endsWith("/analyses/analysis-1/evidence")) {
      return json({ analysisId: "analysis-1", postingVersionId: "version-1", sourceText,
        spans: [
          { id: "req-grad", category: "GRADUATION",
            value: { earliest: "2027-12", latest: "2029-06" }, priority: "REQUIRED",
            evidenceText: gradEvidence, startOffset: 0,
            endOffset: gradEvidence.length, verificationStatus: "VERIFIED" },
          { id: "req-python", category: "SKILL", value: "python", priority: "REQUIRED",
            evidenceText: pythonEvidence, startOffset: gradEvidence.length + 1,
            endOffset: gradEvidence.length + 1 + pythonEvidence.length,
            verificationStatus: "VERIFIED" },
        ] });
    }
    if (url.endsWith("/analyses/analysis-1")) {
      return json({ id: "analysis-1", jobId: "job-1", postingId: "posting-1",
        postingVersionId: "version-1", profileSnapshotId: "snapshot-1",
        parentAnalysisId: null, revisionNo: 1, extractorVersion: "baseline-1",
        ruleVersion: "1", eligibilityResult: "NOT_A_MATCH_ON_STATED_RULES",
        requiredSkills: { matched: 1, total: 1 },
        preferredSkills: { matched: 0, total: 1 },
        requirements: [
          { id: "req-grad", category: "GRADUATION",
            value: { earliest: "2027-12", latest: "2029-06" }, priority: "REQUIRED",
            evidenceText: gradEvidence, startOffset: 0,
            endOffset: gradEvidence.length, verificationStatus: "VERIFIED" },
          { id: "req-python", category: "SKILL", value: "python", priority: "REQUIRED",
            evidenceText: pythonEvidence, startOffset: gradEvidence.length + 1,
            endOffset: gradEvidence.length + 1 + pythonEvidence.length,
            verificationStatus: "VERIFIED" },
        ],
        decisions: [
          { id: "dec-1", requirementId: "req-grad", category: "GRADUATION",
            status: "DOES_NOT_MEET", reasonCode: "GRADUATION_OUTSIDE_RANGE" },
          { id: "dec-2", requirementId: "req-python", category: "SKILL",
            status: "MEETS", reasonCode: "SKILL_PRESENT" },
          { id: "dec-3", requirementId: null, category: "CPT",
            status: "UNKNOWN", reasonCode: "CPT_NOT_MENTIONED" },
        ],
        createdAt: "2026-12-29T00:00:05Z" });
    }
    return json({ code: "NOT_FOUND" }, 404);
  });

  await page.goto("/");
  await expect(page.getByRole("heading", { name: "Shortlist" })).toBeVisible();
  await page.getByLabel("Email").fill("demo@example.com");
  await page.getByLabel("Password").fill("correct-horse-1");
  await page.getByRole("button", { name: "Sign in" }).click();

  await page.getByLabel("Graduation month").fill("2030-05");
  await page.getByLabel(/Fields/).fill("Computer Science");
  await page.getByLabel(/Skills/).fill("python");
  await page.getByRole("button", { name: "Create profile" }).click();
  await expect(page.getByText("Profile (version 1)")).toBeVisible();

  await page.getByLabel("Posting URL").fill("https://example.com/jobs/1");
  await page.getByLabel("Posting text").fill(sourceText);
  await page.getByRole("button", { name: "Analyze" }).click();

  await expect(page.getByText("Not a match on stated rules")).toBeVisible();
  await expect(page.getByText("Required skills 1/1 confirmed")).toBeVisible();
  // The unstated CPT condition renders as an explicit unknown, not a pass.
  await expect(page.getByLabel("CPT: Unknown")).toBeVisible();
  // Evidence is highlighted in the source text.
  await expect(page.locator("mark", { hasText: gradEvidence })).toBeVisible();
  await expect(page.locator("mark", { hasText: pythonEvidence })).toBeVisible();

  // Keyboard: focus first card, arrow down moves to the next card.
  const firstCard = page.getByLabel("GRADUATION: Does not meet");
  await firstCard.focus();
  await page.keyboard.press("ArrowDown");
  await expect(page.getByLabel("SKILL: Meets")).toBeFocused();
});
