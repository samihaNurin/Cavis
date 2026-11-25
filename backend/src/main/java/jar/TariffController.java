package jar;

import org.springframework.web.bind.annotation.*;
import org.springframework.http.ResponseEntity;
import java.util.List;

@RestController
@RequestMapping("/api/tariffs")
@CrossOrigin(origins = "http://localhost:5173")
public class TariffController {

    private final TariffRepository repository;

    public TariffController(TariffRepository repository) {
        this.repository = repository;
    }

    @GetMapping("/{hsCode}")
    public ResponseEntity<TariffRate> getTariff(
            @PathVariable("hsCode") String hsCode) {

        return repository.findById(hsCode)
                .map(ResponseEntity::ok)
                .orElseGet(() ->
                    ResponseEntity.notFound().build());
    }

    @GetMapping("/search")
    public List<TariffRate> searchTariffs(
            @RequestParam("keyword") String keyword) {

        if (keyword.isBlank()) {
            return List.of();
        }

        return repository
            .findByDescriptionContainingIgnoreCase(keyword);
    }

    @GetMapping("/count")
    public long countTariffs() {
        return repository.count();
    }
}