// Typed client for the Shortlist API. Auth is HTTP Basic against the
// Spring Boot API; credentials live in memory only, never in storage.

export interface Credentials { email: string; password: string }

export interface Profile {
  id: string; version: number; graduationMonth: string; degreeLevel: string;
  fields: string[]; authorizationCategory: string;
  skills: { skillKey: string; proficiency: string | null }[];
}

export interface PostingSummary {
  id: string; sourceUrl: string; title: string | null;
  company: string | null; jobFamily: string | null; createdAt: string;
}

export interface Job {
  jobId: string; status: string; attemptCount: number;
  analysisId: string | null; eligibilityResult: string | null;
  duplicate: boolean; createdAt: string; finishedAt: string | null;
}

export interface Requirement {
  id: string; category: string; value: unknown; priority: string;
  evidenceText: string; startOffset: number; endOffset: number;
  verificationStatus: string;
}

export interface Decision {
  id: string; requirementId: string | null; category: string;
  status: string; reasonCode: string;
}

export interface Analysis {
  id: string; jobId: string; postingId: string; postingVersionId: string;
  profileSnapshotId: string; parentAnalysisId: string | null; revisionNo: number;
  extractorVersion: string; ruleVersion: string; eligibilityResult: string;
  requiredSkills: { matched: number; total: number };
  preferredSkills: { matched: number; total: number };
  requirements: Requirement[]; decisions: Decision[]; createdAt: string;
}

export interface Evidence {
  analysisId: string; postingVersionId: string; sourceText: string;
  spans: Requirement[];
}

export interface Dashboard {
  postingCount: number; analysisCount: number;
  eligibilityCounts: Record<string, number>;
  jobStatusCounts: Record<string, number>;
  trackerStatusCounts: Record<string, number>;
  unknownDecisionCount: number;
}

export class ApiError extends Error {
  constructor(public status: number, message: string) { super(message); }
}

async function call<T>(creds: Credentials | null, path: string,
                       init: RequestInit = {}): Promise<T> {
  const headers: Record<string, string> = { "Content-Type": "application/json" };
  if (creds) headers.Authorization = "Basic " + btoa(`${creds.email}:${creds.password}`);
  const res = await fetch(path, { ...init, headers });
  if (!res.ok) {
    throw new ApiError(res.status,
      res.status === 401 ? "Email or password not accepted."
        : res.status === 404 ? "Not found."
        : `Request failed (${res.status}).`);
  }
  return (await res.json()) as T;
}

export const api = {
  register: (email: string, password: string) =>
    call<{ id: string; email: string }>(null, "/api/v1/auth/register", {
      method: "POST", body: JSON.stringify({ email, password }),
    }),
  dashboard: (c: Credentials) => call<Dashboard>(c, "/api/v1/dashboard"),
  createProfile: (c: Credentials, body: unknown) =>
    call<Profile>(c, "/api/v1/profiles", { method: "POST", body: JSON.stringify(body) }),
  updateProfile: (c: Credentials, id: string, body: unknown) =>
    call<Profile>(c, `/api/v1/profiles/${id}`, { method: "PATCH", body: JSON.stringify(body) }),
  listPostings: (c: Credentials) =>
    call<{ items: PostingSummary[]; totalElements: number }>(c, "/api/v1/postings?size=50"),
  createPosting: (c: Credentials, body: unknown) =>
    call<{ id: string; versionNo: number; duplicate: boolean }>(c, "/api/v1/postings", {
      method: "POST", body: JSON.stringify(body),
    }),
  enqueueAnalysis: (c: Credentials, postingId: string, profileId: string) =>
    call<Job>(c, `/api/v1/postings/${postingId}/analyses`, {
      method: "POST", body: JSON.stringify({ profileId }),
    }),
  getJob: (c: Credentials, jobId: string) => call<Job>(c, `/api/v1/jobs/${jobId}`),
  getAnalysis: (c: Credentials, id: string) => call<Analysis>(c, `/api/v1/analyses/${id}`),
  getEvidence: (c: Credentials, id: string) =>
    call<Evidence>(c, `/api/v1/analyses/${id}/evidence`),
  correct: (c: Credentials, analysisId: string, requirementId: string,
            correctedValue: unknown, reason: string) =>
    call<{ correctionId: string; jobId: string; status: string }>(
      c, `/api/v1/analyses/${analysisId}/corrections`, {
        method: "POST",
        body: JSON.stringify({ requirementId, correctedValue, reason }),
      }),
  setTracker: (c: Credentials, postingId: string, status: string) =>
    call<{ postingId: string; status: string }>(c, `/api/v1/postings/${postingId}/tracker`, {
      method: "PATCH", body: JSON.stringify({ status }),
    }),
};

/** Poll a job until it leaves QUEUED/RUNNING or the deadline passes. */
export async function pollJob(c: Credentials, jobId: string,
                              onTick: (job: Job) => void,
                              timeoutMs = 120_000): Promise<Job> {
  const deadline = Date.now() + timeoutMs;
  for (;;) {
    const job = await api.getJob(c, jobId);
    onTick(job);
    if (job.status !== "QUEUED" && job.status !== "RUNNING") return job;
    if (Date.now() > deadline) return job;
    await new Promise((r) => setTimeout(r, 1500));
  }
}
