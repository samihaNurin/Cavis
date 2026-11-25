package jar;

import java.util.Map;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/products")
@CrossOrigin(origins = {
    "http://localhost:5173",
    "http://127.0.0.1:5173"
})
public class ProductRecognitionController {

    private final ProductRecognitionService service;

    public ProductRecognitionController(
            ProductRecognitionService service) {
        this.service = service;
    }

    @GetMapping("/recognize")
    public ResponseEntity<?> recognize(
            @RequestParam("productName") String productName) {

        try {
            return ResponseEntity.ok(
                service.recognize(productName)
            );

        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest()
                .body(Map.of("error", e.getMessage()));
        }
    }
}