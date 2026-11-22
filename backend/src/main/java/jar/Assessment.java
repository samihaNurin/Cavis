package jar;

import jakarta.persistence.*;
import java.time.Instant;

@Entity
public class Assessment {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    public Long id;

    public String productName;
    public String hsCode;
    public double invoiceValue;
    public double assessedDuty;
    public double sampleRate;
    public double estimatedDuty;
    public double difference;

    // MATCHED, FLAGGED, OFFICER_EXPLAINED, APPROVED, ESCALATED, CLARIFICATION_REQUESTED
    public String status;
    public String importerPhone;

    @Column(length = 2000)
    public String officerExplanation;
    public String supervisorDecision;
    @Column(length = 2000)
    public String supervisorNote;

    public String smsStatus;
    public String createdAt;

    @Column(length = 8000)
    public String history = "";

    public void log(String action, String note) {
        String extra = (note == null || note.isBlank()) ? "" : " | " + note;
        history += Instant.now() + " | " + action + extra + "\n";
    }
}
