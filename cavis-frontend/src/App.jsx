
import { useEffect, useState } from "react";
import "./App.css";

function App() {useEffect(() => {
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
  const pages = [
    "Dashboard",
    "New Assessment",
    "Customs Officer",
    "Supervisory Authority"
  ];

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

    <button
      onClick={() => setMessage("Form captured! Backend submission is next.")}
    >
      Submit Assessment
    </button>

    <p>{message}</p>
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
