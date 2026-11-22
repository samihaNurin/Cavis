import { useEffect, useState } from "react";
import "./App.css";

function App() {
  useEffect(() => {
    fetch("http://localhost:8080/api/hello")
      .then((response) => response.text())
      .then((data) => console.log("Backend says:", data))
      .catch((error) => console.error("Backend error:", error));
  }, []);

  const [page, setPage] = useState("Dashboard");
  const [assessment, setAssessment] = useState({
    productName: "",
    hsCode: "",
    invoiceValue: "",
    assessedDuty: ""
  });

  const [message, setMessage] = useState("");
  const [isSubmitting, setIsSubmitting] = useState(false);
  const [isError, setIsError] = useState(false);

  const pages = [
    "Dashboard",
    "New Assessment",
    "Customs Officer",
    "Supervisory Authority"
  ];

  async function handleSubmit() {
    setMessage("");
    setIsError(false);

    const invoiceValue = Number(assessment.invoiceValue);
    const assessedDuty = Number(assessment.assessedDuty);

    if (!assessment.productName.trim() || !assessment.hsCode.trim()) {
      setIsError(true);
      setMessage("Product name and HS code are required.");
      return;
    }
    if (assessment.invoiceValue === "" || invoiceValue <= 0) {
      setIsError(true);
      setMessage("Invoice value must be greater than 0.");
      return;
    }
    if (assessment.assessedDuty === "" || assessedDuty < 0) {
      setIsError(true);
      setMessage("Assessed duty must be 0 or more.");
      return;
    }

    setIsSubmitting(true);
    try {
      const response = await fetch("http://localhost:8080/api/assessments", {
        method: "POST",
        headers: { "Content-Type": "application/json" },
        body: JSON.stringify({
          productName: assessment.productName.trim(),
          hsCode: assessment.hsCode.trim(),
          invoiceValue,
          assessedDuty
        })
      });
      const data = await response.json().catch(() => ({}));

      if (!response.ok) {
        setIsError(true);
        setMessage(data.error || `Server error (${response.status}).`);
      } else {
        setMessage(data.message || "Assessment submitted.");
        setAssessment({
          productName: "",
          hsCode: "",
          invoiceValue: "",
          assessedDuty: ""
        });
      }
    } catch (error) {
      console.error("Submit failed:", error);
      setIsError(true);
      setMessage("We couldn't submit your assessment right now. Please try again in a moment.");
    } finally {
      setIsSubmitting(false);
    }
  }

  return (
    <div className="app">
      <aside className="sidebar">
        <h1>CAVIS</h1>
        <p>Customs Assessment Verification & Integrity System</p>

        {pages.map((item) => (
          <button
            key={item}
            onClick={() => setPage(item)}
            className={page === item ? "active" : ""}
          >
            {item}
          </button>
        ))}
      </aside>

      <main className="main">
        <header>
          <h2>{page}</h2>
          <span>Prototype • Demo Mode</span>
        </header>

        {page === "Dashboard" && (
          <section>
            <h3>Welcome to CAVIS</h3>
            <p>Monitor customs assessments and review discrepancies.</p>
            <div className="cards">
              <div className="card"><h3>0</h3>Total Assessments</div>
              <div className="card"><h3>0</h3>Flagged Cases</div>
              <div className="card"><h3>0</h3>Resolved Cases</div>
            </div>
          </section>
        )}

        {page === "New Assessment" && (
          <section>
            <h3>Create an Assessment</h3>

            <input
              placeholder="Product name"
              value={assessment.productName}
              onChange={(e) =>
                setAssessment({ ...assessment, productName: e.target.value })
              }
            />

            <input
              placeholder="HS code"
              value={assessment.hsCode}
              onChange={(e) =>
                setAssessment({ ...assessment, hsCode: e.target.value })
              }
            />

            <input
              type="number"
              placeholder="Invoice value (BDT)"
              value={assessment.invoiceValue}
              onChange={(e) =>
                setAssessment({ ...assessment, invoiceValue: e.target.value })
              }
            />

            <input
              type="number"
              placeholder="Assessed duty (BDT)"
              value={assessment.assessedDuty}
              onChange={(e) =>
                setAssessment({ ...assessment, assessedDuty: e.target.value })
              }
            />

            <button onClick={handleSubmit} disabled={isSubmitting}>
              {isSubmitting ? "Submitting..." : "Submit Assessment"}
            </button>

            <p style={{ color: isError ? "crimson" : "green" }}>{message}</p>
          </section>
        )}

        {page === "Customs Officer" && (
          <section>
            <h3>Officer Review Portal</h3>
            <p>Flagged assessment cases will appear here.</p>
          </section>
        )}

        {page === "Supervisory Authority" && (
          <section>
            <h3>Authority Review Portal</h3>
            <p>Supervisors will review officer explanations here.</p>
          </section>
        )}
      </main>
    </div>
  );
}

export default App;