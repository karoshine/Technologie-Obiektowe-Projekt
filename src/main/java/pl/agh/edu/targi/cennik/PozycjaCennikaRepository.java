package pl.agh.edu.targi.cennik;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PozycjaCennikaRepository extends JpaRepository<PozycjaCennika, Long> {

    Optional<PozycjaCennika> findByTypStoiskaAndStrefa(TypStoiska typStoiska, Strefa strefa);
}
