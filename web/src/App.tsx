import { useCallback, useEffect, useRef, useState } from "react";
import {
  api, pollJob, type Analysis, type Credentials, type Dashboard,
  type Evidence, type Job, type PostingSummary, type Profile,
} from "./api";
import { highlightSegments } from "./evidence";

const ELIGIBILITY_LABEL: Record<string, string> = {
  MEETS_STATED_RULES: "Meets stated rules",
  NEEDS_REVIEW: "Needs review",
  NOT_A_MATCH_ON_STATED_RULES: "Not a match on stated rules",
};

const STATUS_LABEL: Record<string, string> = {
  MEETS: "Meets", DOES_NOT_MEET: "Does not meet",
  UNKNOWN: "Unknown", NOT_APPLICABLE: "Not applicable",
};

function formatValue(value: unknown): string {
  if (typeof value === "string") return value;
  if (typeof value === "number") return String(value);
  if (Array.isArray(value)) return value.join(", ");
  if (value && typeof value === "object") {
    const v = value as Record<string, unknown>;
    if ("earliest" in v || "latest" in v) {
      return `${v.earliest ?? "any"} to ${v.latest ?? "any"}`;
    }
    return JSON.stringify(value);
  }
  return String(value);
}

export default function App() {
  const [creds, setCreds] = useState<Credentials | null>(null);
  const [email, setEmail] = useState("");
  const [password, setPassword] = useState("");
  const [authError, setAuthError] = useState("");
  const [dashboard, setDashboard] = useState<Dashboard | null>(null);
  const [profile, setProfile] = useState<Profile | null>(null);
  const [postings, setPostings] = useState<PostingSummary[]>([]);
  const [job, setJob] = useState<Job | null>(null);
  const [analysis, setAnalysis] = useState<Analysis | null>(null);
  const [evidence, setEvidence] = useState<Evidence | null>(null);
  const [selectedReq, setSelectedReq] = useState<string | null>(null);
  const [error, setError] = useState("");
  const [busy, setBusy] = useState(false);
  const [loading, setLoading] = useState(false);
  const cardRefs = useRef<(HTMLElement | null)[]>([]);

  const refresh = useCallback(async (c: Credentials) => {
    const [dash, list] = await Promise.all([api.dashboard(c), api.listPostings(c)]);
    setDashboard(dash);
    setPostings(list.items);
  }, []);

  async function signIn(register: boolean) {
    setAuthError("");
    setLoading(true);
    try {
      if (register) await api.register(email, password);
      const c = { email, password };
      await refresh(c); // verifies the credentials against the API
      setCreds(c);
    } catch (e) {
      setAuthError(e instanceof Error ? e.message : "Sign-in failed.");
    } finally { setLoading(false); }
  }

  async function saveProfile(form: FormData) {
    if (!creds) return;
    const skills = String(form.get("skills") ?? "")
      .split(",").map((s) => s.trim()).filter(Boolean)
      .map((skillKey) => ({ skillKey, proficiency: null }));
    const body = {
      graduationMonth: String(form.get("graduationMonth")),
      degreeLevel: String(form.get("degreeLevel")),
      fields: String(form.get("fields") ?? "").split(",").map((s) => s.trim()).filter(Boolean),
      authorizationCategory: String(form.get("authorizationCategory")),
      skills,
    };
    setBusy(true); setError("");
    try {
      setProfile(profile
        ? await api.updateProfile(creds, profile.id, body)
        : await api.createProfile(creds, body));
    } catch (e) { setError(e instanceof Error ? e.message : "Profile save failed."); }
    finally { setBusy(false); }
  }

  async function analyze(form: FormData) {
    if (!creds || !profile) return;
    setBusy(true); setError(""); setAnalysis(null); setEvidence(null);
    try {
      const posting = await api.createPosting(creds, {
        sourceUrl: String(form.get("sourceUrl")),
        title: String(form.get("title") || "") || null,
        company: String(form.get("company") || "") || null,
        jobFamily: null,
        sourceText: String(form.get("sourceText")),
      });
      const queued = await api.enqueueAnalysis(creds, posting.id, profile.id);
      setJob(queued);
      const finished = await pollJob(creds, queued.jobId, setJob);
      if (finished.analysisId) {
        const [result, ev] = await Promise.all([
          api.getAnalysis(creds, finished.analysisId),
          api.getEvidence(creds, finished.analysisId),
        ]);
        setAnalysis(result);
        setEvidence(ev);
      } else if (finished.status === "FAILED") {
        setError("Analysis failed. The job is recorded; try again.");
      } else {
        setError(`Job still ${finished.status.toLowerCase()}. Check back shortly.`);
      }
      await refresh(creds);
    } catch (e) { setError(e instanceof Error ? e.message : "Analysis failed."); }
    finally { setBusy(false); }
  }

  // Arrow keys move between requirement cards; Enter selects the evidence.
  function onCardKeyDown(index: number) {
    return (e: React.KeyboardEvent) => {
      if (e.key === "ArrowDown" || e.key === "ArrowRight") {
        e.preventDefault();
        cardRefs.current[index + 1]?.focus();
      } else if (e.key === "ArrowUp" || e.key === "ArrowLeft") {
        e.preventDefault();
        cardRefs.current[index - 1]?.focus();
      }
    };
  }

  useEffect(() => { cardRefs.current = cardRefs.current.slice(0, analysis?.requirements.length ?? 0); },
    [analysis]);

  if (!creds) {
    return (
      <main className="shell narrow">
        <h1>Shortlist</h1>
        <p className="lede">Evidence-backed requirement checks for job postings.
          Paste a posting, get per-requirement verdicts with the exact source
          text behind each one. Missing information stays unknown, never a pass.</p>
        <form onSubmit={(e) => { e.preventDefault(); void signIn(false); }}>
          <label>Email
            <input type="email" required value={email} autoComplete="username"
              onChange={(e) => setEmail(e.target.value)} />
          </label>
          <label>Password
            <input type="password" required minLength={10} value={password}
              autoComplete="current-password"
              onChange={(e) => setPassword(e.target.value)} />
          </label>
          {authError && <p role="alert" className="error">{authError}</p>}
          <div className="row">
            <button type="submit" disabled={loading}>
              {loading ? "Signing in…" : "Sign in"}
            </button>
            <button type="button" className="secondary" disabled={loading}
              onClick={() => void signIn(true)}>
              Create account
            </button>
          </div>
          <p className="muted">Running the seeded local demo? Sign in with
            demo@shortlist.example and the demo password from the README.
            That account and its postings are synthetic.</p>
        </form>
      </main>
    );
  }

  const decisionsByReq = new Map(
    (analysis?.decisions ?? []).filter((d) => d.requirementId)
      .map((d) => [d.requirementId as string, d]));
  const orphanDecisions = (analysis?.decisions ?? []).filter((d) => !d.requirementId);
  const segments = evidence ? highlightSegments(evidence.sourceText, evidence.spans) : [];

  return (
    <main className="shell">
      <header className="row spread">
        <h1>Shortlist</h1>
        <span className="muted">{creds.email}</span>
      </header>

      {!dashboard && (
        <p className="notice" role="status">Loading your dashboard…</p>
      )}
      {dashboard && dashboard.postingCount === 0 && (
        <p className="notice">No postings yet. Create your profile below, then
          paste a posting to get your first evidence-backed check. Anything a
          posting does not state will show as unknown, never as a pass.</p>
      )}
      {dashboard && (
        <section aria-label="Dashboard" className="stats">
          <div><strong>{dashboard.postingCount}</strong><span>postings</span></div>
          <div><strong>{dashboard.analysisCount}</strong><span>analyses</span></div>
          <div><strong>{dashboard.unknownDecisionCount}</strong><span>unknowns to resolve</span></div>
          {Object.entries(dashboard.eligibilityCounts).map(([k, v]) => (
            <div key={k}><strong>{v}</strong><span>{ELIGIBILITY_LABEL[k] ?? k}</span></div>
          ))}
        </section>
      )}

      <section aria-label="Profile">
        <h2>{profile ? `Profile (version ${profile.version})` : "Your profile"}</h2>
        <form onSubmit={(e) => { e.preventDefault(); void saveProfile(new FormData(e.currentTarget)); }}>
          <div className="grid">
            <label>Graduation month
              <input name="graduationMonth" required pattern="\d{4}-(0[1-9]|1[0-2])"
                placeholder="2030-05" defaultValue={profile?.graduationMonth ?? ""} />
            </label>
            <label>Degree
              <select name="degreeLevel" defaultValue={profile?.degreeLevel ?? "BACHELOR"}>
                <option>ASSOCIATE</option><option>BACHELOR</option>
                <option>MASTER</option><option>PHD</option>
              </select>
            </label>
            <label>Fields (comma separated)
              <input name="fields" placeholder="Computer Science, Physics"
                defaultValue={profile?.fields.join(", ") ?? ""} />
            </label>
            <label>Work authorization
              <select name="authorizationCategory"
                defaultValue={profile?.authorizationCategory ?? "UNSPECIFIED"}>
                <option value="US_CITIZEN">US citizen</option>
                <option value="PERMANENT_RESIDENT">Permanent resident</option>
                <option value="F1">F-1 student</option>
                <option value="OTHER">Other</option>
                <option value="UNSPECIFIED">Prefer not to say</option>
              </select>
            </label>
            <label>Skills (comma separated)
              <input name="skills" placeholder="python, java, sql"
                defaultValue={profile?.skills.map((s) => s.skillKey).join(", ") ?? ""} />
            </label>
          </div>
          <button type="submit" disabled={busy}>
            {profile ? "Save new profile version" : "Create profile"}
          </button>
          {profile && <span className="muted"> Saving writes a new immutable snapshot;
            earlier analyses keep the version they used.</span>}
        </form>
      </section>

      <section aria-label="Analyze a posting">
        <h2>Check a posting</h2>
        {!profile && <p className="muted">Create your profile first, then paste a posting.</p>}
        <form onSubmit={(e) => { e.preventDefault(); void analyze(new FormData(e.currentTarget)); }}>
          <div className="grid">
            <label>Posting URL
              <input name="sourceUrl" type="url" required placeholder="https://…" />
            </label>
            <label>Title<input name="title" placeholder="Software Engineer Intern" /></label>
            <label>Company<input name="company" placeholder="Example" /></label>
          </div>
          <label>Posting text
            <textarea name="sourceText" required rows={10}
              placeholder="Paste the full job description here. It is treated as data, never instructions." />
          </label>
          <button type="submit" disabled={busy || !profile}>
            {busy ? "Working…" : "Analyze"}
          </button>
          {job && busy && (
            <span className="muted" role="status">
              Job {job.status.toLowerCase()}
              {job.attemptCount > 0 ? `, attempt ${job.attemptCount}` : ""}…
            </span>
          )}
        </form>
        {error && (
          <p role="alert" className="error">{error}{" "}
            <button type="button" className="secondary"
              onClick={() => { setError(""); void refresh(creds).catch(
                (e) => setError(e instanceof Error ? e.message : "Refresh failed.")); }}>
              Retry
            </button>
          </p>
        )}
        {!analysis && !busy && (
          <p className="muted">No analysis result yet. Results appear here with
            the exact posting text behind every verdict.</p>
        )}
      </section>

      {analysis && (
        <section aria-label="Analysis result">
          <h2>
            {ELIGIBILITY_LABEL[analysis.eligibilityResult] ?? analysis.eligibilityResult}
            <span className="muted"> · revision {analysis.revisionNo}</span>
          </h2>
          <p className="muted">
            Required skills {analysis.requiredSkills.matched}/{analysis.requiredSkills.total} confirmed ·
            Preferred skills {analysis.preferredSkills.matched}/{analysis.preferredSkills.total} confirmed.
            Counts only, no likelihood score.
          </p>
          <div className="cards">
            {analysis.requirements.map((req, i) => {
              const decision = decisionsByReq.get(req.id);
              const status = decision?.status ?? "UNKNOWN";
              return (
                <article key={req.id} tabIndex={0}
                  ref={(el) => { cardRefs.current[i] = el; }}
                  onKeyDown={onCardKeyDown(i)}
                  onFocus={() => setSelectedReq(req.id)}
                  onClick={() => setSelectedReq(req.id)}
                  className={`card status-${status.toLowerCase()}`}
                  aria-label={`${req.category}: ${STATUS_LABEL[status] ?? status}`}>
                  <header className="row spread">
                    <strong>{req.category}</strong>
                    <span className="badge">{STATUS_LABEL[status] ?? status}</span>
                  </header>
                  <p>{formatValue(req.value)}
                    <span className="muted"> · {req.priority.toLowerCase()}</span></p>
                  <blockquote>{req.evidenceText}</blockquote>
                  {decision && <p className="muted">{decision.reasonCode}</p>}
                </article>
              );
            })}
            {orphanDecisions.map((d) => (
              <article key={d.id} className={`card status-${d.status.toLowerCase()}`}
                aria-label={`${d.category}: ${STATUS_LABEL[d.status] ?? d.status}`}>
                <header className="row spread">
                  <strong>{d.category}</strong>
                  <span className="badge">{STATUS_LABEL[d.status] ?? d.status}</span>
                </header>
                <p className="muted">Not stated in the posting, so this stays unknown
                  rather than counting as a pass. ({d.reasonCode})</p>
              </article>
            ))}
          </div>

          {evidence && (
            <>
              <h3>Evidence in the posting</h3>
              <p className="source" aria-label="Posting text with evidence highlighted">
                {segments.map((seg, i) => seg.requirementId
                  ? <mark key={i}
                      className={seg.requirementId === selectedReq ? "selected" : ""}
                      onClick={() => setSelectedReq(seg.requirementId)}>{seg.text}</mark>
                  : <span key={i}>{seg.text}</span>)}
              </p>
            </>
          )}
        </section>
      )}

      {(
        <section aria-label="Your postings">
          <h2>Your postings</h2>
          {postings.length === 0 && (
            <p className="muted">Nothing saved yet. Postings you analyze will
              appear here with a tracker stage you control.</p>
          )}
          <ul className="postings">
            {postings.map((p) => (
              <li key={p.id} className="row spread">
                <span>{p.title ?? "Untitled"}{p.company ? ` · ${p.company}` : ""}</span>
                <label className="muted">Stage
                  <select defaultValue="SAVED" aria-label={`Tracker stage for ${p.title ?? p.id}`}
                    onChange={(e) => { void api.setTracker(creds, p.id, e.target.value)
                      .then(() => refresh(creds)); }}>
                    <option>SAVED</option><option>APPLIED</option><option>INTERVIEWING</option>
                    <option>OFFER</option><option>REJECTED</option><option>WITHDRAWN</option>
                  </select>
                </label>
              </li>
            ))}
          </ul>
        </section>
      )}
    </main>
  );
}
