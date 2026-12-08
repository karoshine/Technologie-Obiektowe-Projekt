package pl.agh.edu.targi.umowa;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UmowaRepository extends JpaRepository<Umowa, Long> {

    Optional<Umowa> findByNumer(String numer);

    List<Umowa> findByNumerStartingWith(String prefix);

    boolean existsByKlientId(Long klientId);

    boolean existsByBiuroId(Long biuroId);
}
