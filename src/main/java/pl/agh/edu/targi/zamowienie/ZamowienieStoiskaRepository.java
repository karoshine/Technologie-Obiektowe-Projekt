package pl.agh.edu.targi.zamowienie;

import org.springframework.data.jpa.repository.JpaRepository;

public interface ZamowienieStoiskaRepository extends JpaRepository<ZamowienieStoiska, Long> {

    boolean existsByPozycjaCennikaId(Long pozycjaCennikaId);

    boolean existsByWykonawcaId(Long wykonawcaId);
}
