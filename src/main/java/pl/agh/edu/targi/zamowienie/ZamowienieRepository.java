package pl.agh.edu.targi.zamowienie;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ZamowienieRepository extends JpaRepository<Zamowienie, Long> {

    Optional<Zamowienie> findByNumer(String numer);

    List<Zamowienie> findByNumerStartingWith(String prefix);

    boolean existsByUmowaId(Long umowaId);

    List<Zamowienie> findByUmowaId(Long umowaId);
}
