package pl.agh.edu.targi.naleznosc;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NaleznoscRepository extends JpaRepository<Naleznosc, Long> {

    Optional<Naleznosc> findByZamowienieId(Long zamowienieId);

    Optional<Naleznosc> findByZamowienieNumer(String numer);

    List<Naleznosc> findByStatus(StatusNaleznosci status);
}
