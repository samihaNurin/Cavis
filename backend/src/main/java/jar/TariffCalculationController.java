package jar;

import java.math.BigDecimal;
import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/tariffs")
@CrossOrigin(origins = {
    "http://localhost:5173",
    "http://127.0.0.1:5173"
})
public class TariffCalculationController {

    private final TariffCalculationService service;

    public TariffCalculationController(
            TariffCalculationService service) {
        this.service = service;
    }

    @GetMapping("/calculate")
    public ResponseEntity<?> calculate(
            @RequestParam("hsCode") String hsCode,
            @RequestParam("assessableValue")
            BigDecimal assessableValue) {

        try {
            return ResponseEntity.ok(
                service.calculate(hsCode, assessableValue)
            );

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }
}