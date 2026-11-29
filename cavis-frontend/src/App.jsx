import { useCallback, useEffect, useState } from "react";
import "./App.css";

// Backend address: set VITE_API_BASE_URL at build time for the deployed site.
// Falls back to the local backend for development.
const BASE = (import.meta.env.VITE_API_BASE_URL || "http://localhost:8080").replace(/\/+$/, "");
const API = `${BASE}/api/assessments`;
const TIMEOUT_MS = 30000; // a free-tier host can take a while to wake up
const EMPTY = { productName: "", hsCode: "", invoiceValue: "", assessedDuty: "", importerPhone: "" };
const FRIENDLY = "We couldn't reach the server right now. Please try again in a moment.";
const isNetworkError = (e) => e instanceof TypeError || e?.name === "AbortError";

const money = (n) =>
  "BDT " + Number(n).toLocaleString("en-US", { minimumFractionDigits: 2, maximumFractionDigits: 2 });
const label = (s) => s.replaceAll("_", " ").toLowerCase();

async function call(url, options = {}) {
  const controller = new AbortController();
  const timer = setTimeout(() => controller.abort(), TIMEOUT_MS);
  try {
    const res = await fetch(url, { ...options, signal: controller.signal });
    const data = await res.json().catch(() => ({}));
    if (!res.ok) throw new Error(data.error || data.message || `Request failed (${res.status}).`);
    return data;
  } finally {
    clearTimeout(timer);
  }
}
const postJson = (url, body) =>
  call(url, { method: "POST", headers: { "Content-Type": "application/json" }, body: JSON.stringify(body) });

const box = { border: "1px solid #d5dde5", borderRadius: 8, padding: 14, margin: "12px 0", background: "#fff" };
const wide = { width: "100%", minHeight: 70, padding: 8, boxSizing: "border-box", margin: "8px 0" };

function CaseSummary({ c }) {
  return (
    <>
      <strong>#{c.id} {c.productName}</strong> (HS {c.hsCode}) - {label(c.status)}
      <div>Invoice {money(c.invoiceValue)} | Estimated duty {money(c.estimatedDuty)} (sample rate {Math.round(c.sampleRate * 100)}%) | Assessed {money(c.assessedDuty)} | Difference {money(c.difference)}</div>
      {c.officerExplanation && <div><strong>Officer explanation:</strong> {c.officerExplanation}</div>}
      {c.supervisorDecision && (
        <div><strong>Supervisor decision:</strong> {label(c.supervisorDecision)}{c.supervisorNote ? ` - ${c.supervisorNote}` : ""}</div>
      )}
      {c.smsStatus && <div>SMS status: {c.smsStatus}</div>}
      <details>
        <summary>Case history</summary>
        <pre style={{ whiteSpace: "pre-wrap" }}>{c.history}</pre>
      </details>
    </>
  );
}

function App() {
  const [page, setPage] = useState("Dashboard");
  const [form, setForm] = useState(EMPTY);
  const [result, setResult] = useState(null);
  const [cases, setCases] = useState([]);
  const [notes, setNotes] = useState({});
  const [notice, setNotice] = useState({ text: "", error: false });
  const [busy, setBusy] = useState(false);
  const [loading, setLoading] = useState(true);
  const [loadError, setLoadError] = useState(false);

  const pages = ["Dashboard", "New Assessment", "Customs Officer", "Supervisory Authority"];

  const loadCases = useCallback(async () => {
    try {
      const data = await call(API);
      setCases(Array.isArray(data) ? data : []);
      setLoadError(false);
    } catch (e) {
      console.error("Load failed:", e);
      setLoadError(true);
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => { loadCases(); }, [loadCases]);

  function show(text, error = false) { setNotice({ text, error }); }

  async function run(action) {
    setBusy(true);
    show("");
    try {
      await action();
      await loadCases();
    } catch (e) {
      console.error("Action failed:", e);
      show(isNetworkError(e) ? FRIENDLY : e.message, true);
    } finally {
      setBusy(false);
    }
  }

  function submitAssessment() {
    const invoiceValue = Number(form.invoiceValue);
    const assessedDuty = Number(form.assessedDuty);
    if (!form.productName.trim() || !form.hsCode.trim()) return show("Product name and HS code are required.", true);
    if (form.invoiceValue === "" || invoiceValue <= 0) return show("Invoice value must be greater than 0.", true);
    if (form.assessedDuty === "" || assessedDuty < 0) return show("Assessed duty must be 0 or more.", true);

    run(async () => {
      const data = await postJson(API, {
        productName: form.productName.trim(),
        hsCode: form.hsCode.trim(),
        invoiceValue,
        assessedDuty,
        importerPhone: form.importerPhone.trim()
      });
      setResult(data);
      setForm(EMPTY);
      show(data.status === "FLAGGED"
        ? "Assessment saved. The difference was flagged for officer review."
        : "Assessment saved. The assessed duty is within the expected range.");
    });
  }

  function sendExplanation(id) {
    run(async () => {
      await postJson(`${API}/${id}/officer-explanation`, { explanation: notes[id] || "" });
      setNotes({ ...notes, [id]: "" });
      show(`Explanation for case #${id} sent to the supervisor.`);
    });
  }

  function decide(id, decision) {
    run(async () => {
      const data = await postJson(`${API}/${id}/supervisor-decision`, { decision, note: notes[id] || "" });
      setNotes({ ...notes, [id]: "" });
      show(`Case #${id}: ${label(decision)}. SMS status: ${data.smsStatus}.`);
    });
  }

  const forOfficer = cases.filter((c) => c.status === "FLAGGED" || c.status === "CLARIFICATION_REQUESTED");
  const forSupervisor = cases.filter((c) => c.status === "OFFICER_EXPLAINED");
  const flagged = cases.filter((c) => c.status !== "MATCHED").length;
  const resolved = cases.filter((c) => c.status === "APPROVED").length;
  const field = (name, props) => (
    <input value={form[name]} onChange={(e) => setForm({ ...form, [name]: e.target.value })} {...props} />
  );

  return (
    <div className="app">
      <aside className="sidebar">
        <h1>CAVIS</h1>
        <p>Customs Assessment Verification & Integrity System</p>
        {pages.map((item) => (
          <button key={item} onClick={() => { setPage(item); show(""); }} className={page === item ? "active" : ""}>
            {item}
          </button>
        ))}
      </aside>

      <main className="main">
        <header>
          <h2>{page}</h2>
          <span>Prototype • Demo Mode</span>
        </header>

        {notice.text && <p style={{ color: notice.error ? "crimson" : "green" }}>{notice.text}</p>}

        {loadError && (
          <p style={{ color: "crimson" }}>
            We couldn't load the cases. Check your connection, then{" "}
            <button onClick={() => { setLoading(true); loadCases(); }}>try again</button>.
          </p>
        )}

        {page === "Dashboard" && (
          <section>
            <h3>Welcome to CAVIS</h3>
            <p>Monitor customs assessments and review discrepancies. Duty estimates use sample rates, not official tariffs.</p>
            <div className="cards">
              <div className="card"><h3>{cases.length}</h3>Total Assessments</div>
              <div className="card"><h3>{flagged}</h3>Flagged Cases</div>
              <div className="card"><h3>{resolved}</h3>Resolved Cases</div>
            </div>
            {loading && <p>Loading cases...</p>}
            {!loading && !loadError && cases.length === 0 && (
              <p>No assessments yet. Open New Assessment to create the first one.</p>
            )}
            {cases.map((c) => <div key={c.id} style={box}><CaseSummary c={c} /></div>)}
          </section>
        )}

        {page === "New Assessment" && (
          <section>
            <h3>Create an Assessment</h3>
            {field("productName", { placeholder: "Product name" })}
            {field("hsCode", { placeholder: "HS code" })}
            {field("invoiceValue", { type: "number", placeholder: "Invoice value (BDT)" })}
            {field("assessedDuty", { type: "number", placeholder: "Assessed duty (BDT)" })}
            {field("importerPhone", { placeholder: "Phone for SMS updates (optional, test numbers only)" })}
            <button onClick={submitAssessment} disabled={busy}>{busy ? "Submitting..." : "Submit Assessment"}</button>
            {result && <div style={box}><CaseSummary c={result} /></div>}
          </section>
        )}

        {page === "Customs Officer" && (
          <section>
            <h3>Officer Review Portal</h3>
            <p>Demo role: no login yet. Explain why the assessed duty differs from the estimate.</p>
            {forOfficer.length === 0 && <p>No flagged cases are waiting for an explanation.</p>}
            {forOfficer.map((c) => (
              <div key={c.id} style={box}>
                <CaseSummary c={c} />
                {c.supervisorNote && <div>Supervisor asked: {c.supervisorNote}</div>}
                <textarea style={wide} placeholder="Explain the difference (classification, valuation, exemption...)"
                  value={notes[c.id] || ""} onChange={(e) => setNotes({ ...notes, [c.id]: e.target.value })} />
                <button onClick={() => sendExplanation(c.id)} disabled={busy}>Send explanation</button>
              </div>
            ))}
          </section>
        )}

        {page === "Supervisory Authority" && (
          <section>
            <h3>Authority Review Portal</h3>
            <p>Demo role: no login yet. The importer receives one SMS per decision.</p>
            {forSupervisor.length === 0 && <p>No explanations are waiting for a decision.</p>}
            {forSupervisor.map((c) => (
              <div key={c.id} style={box}>
                <CaseSummary c={c} />
                <div><strong>Officer explanation:</strong> {c.officerExplanation}</div>
                <textarea style={wide} placeholder="Note (required if you ask for clarification)"
                  value={notes[c.id] || ""} onChange={(e) => setNotes({ ...notes, [c.id]: e.target.value })} />
                <button onClick={() => decide(c.id, "APPROVED")} disabled={busy}>Approve</button>{" "}
                <button onClick={() => decide(c.id, "CLARIFICATION_REQUESTED")} disabled={busy}>Request clarification</button>{" "}
                <button onClick={() => decide(c.id, "ESCALATED")} disabled={busy}>Escalate</button>
              </div>
            ))}
          </section>
        )}
      </main>
    </div>
  );
}

export default App;
