package pl.agh.edu.targi.zamowienie;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ZamowienieUslugiRepository extends JpaRepository<ZamowienieUslugi, Long> {

    boolean existsByPozycjaCennikaUslugId(Long pozycjaCennikaUslugId);

    boolean existsByWykonawcaId(Long wykonawcaId);

    List<ZamowienieUslugi> findByWykonawcaId(Long wykonawcaId);

    List<ZamowienieUslugi> findByUmowaId(Long umowaId);
}
