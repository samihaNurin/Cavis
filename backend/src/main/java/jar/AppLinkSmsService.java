package jar;

import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;

/**
 * Sends SMS through the Applink SMS API (POST /sms/send).
 * Credentials come from environment variables, never from code.
 * Without credentials it runs in DRY_RUN mode: nothing is sent.
 */
@Service
public class AppLinkSmsService {
    private static final Logger log = LoggerFactory.getLogger(AppLinkSmsService.class);

    private final String baseUrl;
    private final String applicationId;
    private final String password;

    public AppLinkSmsService(
            @Value("${applink.base-url}") String baseUrl,
            @Value("${applink.application-id:}") String applicationId,
            @Value("${applink.password:}") String password) {
        this.baseUrl = baseUrl;
        this.applicationId = applicationId;
        this.password = password;
    }

    public boolean isConfigured() {
        return !applicationId.isBlank() && !password.isBlank();
    }

    /** Returns SENT, DRY_RUN, SKIPPED_INVALID_PHONE or FAILED:<reason>. */
    public String send(String phone, String text) {
        String digits = phone == null ? "" : phone.replaceAll("[^0-9]", "");
        if (digits.length() == 11 && digits.startsWith("01")) digits = "88" + digits;
        if (!(digits.length() == 13 && digits.startsWith("8801"))) return "SKIPPED_INVALID_PHONE";

        String address = "tel:" + digits;
        if (!isConfigured()) {
            log.info("[Applink DRY_RUN] would send to {}: {}", address, text);
            return "DRY_RUN";
        }
        try {
            Map<String, Object> body = Map.of(
                    "version", "1.0",
                    "applicationId", applicationId,
                    "password", password,
                    "message", text,
                    "destinationAddresses", List.of(address));

            Map<?, ?> response = RestClient.create(baseUrl).post()
                    .uri("/sms/send")
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(Map.class);

            String code = response == null ? "" : String.valueOf(response.get("statusCode"));
            if (code.startsWith("S")) return "SENT";
            log.warn("Applink SMS rejected: {}", code);
            return "FAILED:" + code;
        } catch (Exception e) {
            log.warn("Applink SMS call failed: {}", e.getClass().getSimpleName());
            return "FAILED:" + e.getClass().getSimpleName();
        }
    }
}
