package pl.agh.edu.targi.targi;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TargiRepository extends JpaRepository<Targi, Long> {

    Optional<Targi> findByNazwa(String nazwa);

    boolean existsByBiuroId(Long biuroId);
}
