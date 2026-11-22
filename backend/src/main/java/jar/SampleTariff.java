package jar;

import java.util.Map;

/**
 * SAMPLE rates for demo only. These are NOT official Bangladesh customs rates.
 * Replace with a sourced rule set before any real use.
 */
public final class SampleTariff {
    public static final double DEFAULT_RATE = 0.20;
    private static final Map<String, Double> RATES = Map.of(
            "8517", 0.10,
            "8471", 0.05,
            "3304", 0.30,
            "6109", 0.25);

    private SampleTariff() {}

    public static double rateFor(String hsCode) {
        String digits = hsCode == null ? "" : hsCode.replaceAll("[^0-9]", "");
        if (digits.length() < 4) return DEFAULT_RATE;
        return RATES.getOrDefault(digits.substring(0, 4), DEFAULT_RATE);
    }
}
