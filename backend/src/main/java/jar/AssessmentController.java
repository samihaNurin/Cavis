package jar;

import java.time.Instant;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import java.util.Set;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/assessments")
@CrossOrigin(origins = {"http://localhost:5173", "http://127.0.0.1:5173"})
public class AssessmentController {

    private static final Set<String> DECISIONS =
            Set.of("APPROVED", "ESCALATED", "CLARIFICATION_REQUESTED");

    private final AssessmentRepository repo;
private final AppLinkSmsService sms;
private final TariffCalculationService tariffService;

   public AssessmentController(
        AssessmentRepository repo,
        AppLinkSmsService sms,
        TariffCalculationService tariffService) {

    this.repo = repo;
    this.sms = sms;
    this.tariffService = tariffService;
}
    public record CreateRequest(String productName, String hsCode, Double invoiceValue,
                                Double assessedDuty, String importerPhone) {}
    public record ExplainRequest(String explanation) {}
    public record DecisionRequest(String decision, String note) {}

    @GetMapping
    public List<Assessment> list() {
        return repo.findAll(Sort.by(Sort.Direction.DESC, "id"));
    }

    @PostMapping
    public ResponseEntity<?> create(@RequestBody CreateRequest r) {
        if (r.productName() == null || r.productName().isBlank() || r.productName().length() > 100)
            return err(HttpStatus.BAD_REQUEST, "Product name is required (max 100 characters).");
        if (r.hsCode() == null || r.hsCode().isBlank() || r.hsCode().length() > 20)
            return err(HttpStatus.BAD_REQUEST, "HS code is required.");
        if (r.invoiceValue() == null || r.invoiceValue() <= 0)
            return err(HttpStatus.BAD_REQUEST, "Invoice value must be greater than 0.");
        if (r.assessedDuty() == null || r.assessedDuty() < 0)
            return err(HttpStatus.BAD_REQUEST, "Assessed duty must be 0 or more.");

        Assessment a = new Assessment();
        a.productName = r.productName().trim();
        a.hsCode = r.hsCode().trim();
        a.invoiceValue = r.invoiceValue();
        a.assessedDuty = r.assessedDuty();
        a.importerPhone = r.importerPhone() == null ? "" : r.importerPhone().trim();
        TariffCalculationService.CalculationResult result;

try {
    result = tariffService.calculate(
        a.hsCode,
        BigDecimal.valueOf(a.invoiceValue)
    );
} catch (IllegalArgumentException e) {
    return err(HttpStatus.BAD_REQUEST, e.getMessage());
}

if (!"BASELINE_ESTIMATE".equals(result.calculationStatus())) {
    return err(
        HttpStatus.UNPROCESSABLE_ENTITY,
        "Special tariff conditions apply. Manual review required."
    );
}

a.sampleRate = result.totalTaxIncidence()
    .movePointLeft(2)
    .doubleValue();

a.estimatedDuty = result.estimatedDuty().doubleValue();
        a.difference = round2(a.assessedDuty - a.estimatedDuty);
        boolean flagged = a.estimatedDuty == 0
                ? a.difference != 0
                : Math.abs(a.difference) > 0.10 * a.estimatedDuty;
        a.status = flagged ? "FLAGGED" : "MATCHED";
        a.createdAt = Instant.now().toString();
     a.log("SUBMITTED",
    "Baseline tariff estimate using TTI "
    + result.totalTaxIncidence().stripTrailingZeros().toPlainString()
    + "%. Fiscal year: " + result.fiscalYear()
    + ". Source page: " + result.sourcePage()
    + ". Invoice value used as provisional assessable value."
    + " Status: " + a.status);
        return ResponseEntity.ok(repo.save(a));
    }

    @PostMapping("/{id}/officer-explanation")
    public ResponseEntity<?> explain(@PathVariable Long id, @RequestBody ExplainRequest r) {
        Assessment a = repo.findById(id).orElse(null);
        if (a == null) return err(HttpStatus.NOT_FOUND, "Case not found.");
        if (!a.status.equals("FLAGGED") && !a.status.equals("CLARIFICATION_REQUESTED"))
            return err(HttpStatus.CONFLICT, "This case is not waiting for an officer explanation.");
        if (r.explanation() == null || r.explanation().isBlank() || r.explanation().length() > 2000)
            return err(HttpStatus.BAD_REQUEST, "Explanation is required (max 2000 characters).");

        a.officerExplanation = r.explanation().trim();
        a.status = "OFFICER_EXPLAINED";
        a.log("OFFICER_EXPLAINED", a.officerExplanation);
        return ResponseEntity.ok(repo.save(a));
    }

    @PostMapping("/{id}/supervisor-decision")
    public ResponseEntity<?> decide(@PathVariable Long id, @RequestBody DecisionRequest r) {
        Assessment a = repo.findById(id).orElse(null);
        if (a == null) return err(HttpStatus.NOT_FOUND, "Case not found.");
        if (!a.status.equals("OFFICER_EXPLAINED"))
            return err(HttpStatus.CONFLICT, "This case is not waiting for a supervisor decision.");
        if (r.decision() == null || !DECISIONS.contains(r.decision()))
            return err(HttpStatus.BAD_REQUEST, "Decision must be APPROVED, ESCALATED or CLARIFICATION_REQUESTED.");

        a.supervisorDecision = r.decision();
        a.supervisorNote = r.note() == null ? "" : r.note().trim();
        a.status = r.decision();
        a.log("SUPERVISOR_" + r.decision(), a.supervisorNote);

        if (a.importerPhone == null || a.importerPhone.isBlank()) {
            a.smsStatus = "NO_PHONE";
        } else {
            String text = "CAVIS: Case #" + a.id + " update: " + a.status.replace('_', ' ').toLowerCase() + ".";
            a.smsStatus = sms.send(a.importerPhone, text);
        }
        a.log("SMS", a.smsStatus);
        return ResponseEntity.ok(repo.save(a));
    }

    private static double round2(double v) {
        return Math.round(v * 100.0) / 100.0;
    }

    private static ResponseEntity<Map<String, String>> err(HttpStatus s, String msg) {
        return ResponseEntity.status(s).body(Map.of("error", msg));
    }
}
