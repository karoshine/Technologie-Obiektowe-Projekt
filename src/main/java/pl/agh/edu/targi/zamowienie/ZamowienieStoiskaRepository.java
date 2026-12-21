package pl.agh.edu.targi.zamowienie;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import pl.agh.edu.targi.cennik.TypStoiska;

public interface ZamowienieStoiskaRepository extends JpaRepository<ZamowienieStoiska, Long> {

    boolean existsByPozycjaCennikaId(Long pozycjaCennikaId);

    boolean existsByWykonawcaId(Long wykonawcaId);

    List<ZamowienieStoiska> findByWykonawcaId(Long wykonawcaId);

    List<ZamowienieStoiska> findByUmowaId(Long umowaId);

    boolean existsByUmowaId(Long umowaId);

    boolean existsByUmowaIdAndPozycjaCennikaTypStoiska(Long umowaId, TypStoiska typStoiska);
}
