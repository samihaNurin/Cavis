package jar;

import java.math.BigDecimal;
import java.math.RoundingMode;
import org.springframework.stereotype.Service;

@Service
public class TariffCalculationService {

    private final TariffRepository repository;

    public TariffCalculationService(
            TariffRepository repository) {

        this.repository = repository;
    }

    public record CalculationResult(
            String hsCode,
            String description,
            BigDecimal assessableValue,
            BigDecimal totalTaxIncidence,
            BigDecimal estimatedDuty,
            String fiscalYear,
            Integer sourcePage,
            String calculationStatus) {
    }

    public CalculationResult calculate(
            String hsCode,
            BigDecimal assessableValue) {

        if (hsCode == null || !hsCode.matches("\\d{8}")) {
            throw new IllegalArgumentException(
                "A valid 8-digit HS code is required."
            );
        }

        if (assessableValue == null
                || assessableValue.signum() <= 0) {

            throw new IllegalArgumentException(
                "Assessable value must be greater than zero."
            );
        }

        TariffRate tariff = repository.findById(hsCode)
            .orElseThrow(() -> new IllegalArgumentException(
                "HS code not found in tariff database."
            ));

        BigDecimal tti = tariff.getTotalTaxIncidence();

        if (!"BASELINE".equals(tariff.getCalculationStatus())
                || tti == null || tti.signum() < 0) {

            return new CalculationResult(
                tariff.getHsCode(),
                tariff.getDescription(),
                assessableValue,
                tti,
                null,
                tariff.getFiscalYear(),
                tariff.getSourcePage(),
                "REVIEW_REQUIRED"
            );
        }

        BigDecimal estimatedDuty = assessableValue
            .multiply(tti)
            .movePointLeft(2)
            .setScale(2, RoundingMode.HALF_UP);

        return new CalculationResult(
            tariff.getHsCode(),
            tariff.getDescription(),
            assessableValue,
            tti,
            estimatedDuty,
            tariff.getFiscalYear(),
            tariff.getSourcePage(),
            "BASELINE_ESTIMATE"
        );
    }
}