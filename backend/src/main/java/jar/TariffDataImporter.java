package jar;

import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVRecord;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.core.io.ClassPathResource;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Component
public class TariffDataImporter implements CommandLineRunner {

    private final TariffRepository repository;

    public TariffDataImporter(TariffRepository repository) {
        this.repository = repository;
    }

    @Override
    public void run(String... args) throws Exception {

        if (repository.count() > 0) {
            System.out.println(
                "[CAVIS] Tariff database already contains "
                + repository.count() + " records."
            );
            return;
        }

        List<TariffRate> tariffs = new ArrayList<>();
        Set<String> hsCodes = new HashSet<>();

        ClassPathResource resource = new ClassPathResource(
            "tariffs/cavis-tariff-2026-2027.csv"
        );

        try (
            InputStreamReader reader = new InputStreamReader(
                resource.getInputStream(),
                StandardCharsets.UTF_8
            );

            CSVParser parser = CSVFormat.DEFAULT.builder()
                .setHeader()
                .setSkipHeaderRecord(true)
                .setTrim(true)
                .get()
                .parse(reader)
        ) {

            for (CSVRecord row : parser) {

                String hsCode = row.get("hsCode");

                if (!hsCode.matches("\\d{8}")) {
                    throw new IllegalArgumentException(
                        "Invalid HS code: " + hsCode
                    );
                }

                if (!hsCodes.add(hsCode)) {
                    throw new IllegalArgumentException(
                        "Duplicate HS code: " + hsCode
                    );
                }

                BigDecimal cd = parseRate(row.get("customsDuty"));
                BigDecimal sd = parseRate(row.get("supplementaryDuty"));
                BigDecimal vat = parseRate(row.get("vat"));
                BigDecimal ait = parseRate(row.get("advanceIncomeTax"));
                BigDecimal rd = parseRate(row.get("regulatoryDuty"));
                BigDecimal at = parseRate(row.get("advanceTax"));
                BigDecimal tti = parseRate(row.get("totalTaxIncidence"));

                String status = row.get("calculationStatus");

                if (!"BASELINE".equals(status)
                        || cd == null || sd == null
                        || vat == null || ait == null
                        || rd == null || at == null
                        || tti == null) {

                    status = "REVIEW_REQUIRED";
                }

                TariffRate tariff = new TariffRate(
                    hsCode,
                    row.get("description"),
                    cd,
                    sd,
                    vat,
                    ait,
                    rd,
                    at,
                    tti,
                    row.get("fiscalYear"),
                    Integer.valueOf(row.get("sourcePage")),
                    status
                );

                tariffs.add(tariff);
            }
        }

        if (tariffs.size() != 7461) {
            throw new IllegalStateException(
                "Unexpected tariff record count: "
                + tariffs.size()
            );
        }

        repository.saveAll(tariffs);

        System.out.println(
            "[CAVIS] Successfully imported "
            + repository.count() + " tariff records."
        );
    }

    private BigDecimal parseRate(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        try {
            return new BigDecimal(value.trim());
        } catch (NumberFormatException e) {
            return null;
        }
    }
}