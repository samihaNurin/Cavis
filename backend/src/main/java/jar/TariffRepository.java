package jar;

import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface TariffRepository
        extends JpaRepository<TariffRate, String> {

    List<TariffRate> findByDescriptionContainingIgnoreCase(
            String description);
}