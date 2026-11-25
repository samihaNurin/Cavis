
package jar;

import java.util.List;
import java.util.Locale;
import org.springframework.stereotype.Service;

@Service
public class ProductRecognitionService {

    private final TariffRepository repository;

    public ProductRecognitionService(
            TariffRepository repository) {
        this.repository = repository;
    }

    public record RecognitionResult(
            String productName,
            String category,
            String recognitionMethod,
            List<TariffRate> candidates,
            boolean confirmationRequired) {
    }

    public RecognitionResult recognize(String productName) {

        if (productName == null || productName.isBlank()) {
            throw new IllegalArgumentException(
                "Product name is required."
            );
        }

        String name = productName.trim()
                .toLowerCase(Locale.ROOT);

        // Headphones and earphones
        if (name.contains("headphone")
                || name.contains("earphone")
                || name.contains("earbud")
                || name.contains("airpods")
                || name.contains("wh-1000xm")) {

            return matchProduct(
                productName,
                "Headphones",
                List.of("85183000")
            );
        }

        // Laptops
        if (name.contains("laptop")
                || name.contains("macbook")
                || name.contains("thinkpad")
                || name.contains("hp pavilion")
                || name.contains("dell inspiron")
                || name.contains("asus vivobook")) {

            return matchProduct(
                productName,
                "Laptop",
                List.of("84713000")
            );
        }

        // Smartphones
        if (name.contains("iphone")
                || name.contains("smartphone")
                || name.contains("mobile phone")
                || name.matches(".*\\bgalaxy\\s+[samz]\\d.*")
                || name.matches(".*\\bpixel\\s+\\d.*")) {

            return matchProduct(
                productName,
                "Smartphone",
                List.of(
                    "85171300",
                    "98010071",
                    "98010072",
                    "98010079"
                )
            );
        }

        // General database search
        List<TariffRate> candidates =
            repository.findByDescriptionContainingIgnoreCase(
                name
            );

        return new RecognitionResult(
            productName,
            candidates.isEmpty()
                ? "Unknown" : "Unconfirmed",
            candidates.isEmpty()
                ? "NO_MATCH" : "DESCRIPTION_MATCH",
            candidates,
            true
        );
    }

    private RecognitionResult matchProduct(
            String productName,
            String category,
            List<String> hsCodes) {

        List<TariffRate> candidates = hsCodes.stream()
            .map(repository::findById)
            .flatMap(java.util.Optional::stream)
            .toList();

        return new RecognitionResult(
            productName,
            category,
            candidates.isEmpty()
                ? "NO_MATCH" : "PRODUCT_RULE_MATCH",
            candidates,
            true
        );
    }
}
