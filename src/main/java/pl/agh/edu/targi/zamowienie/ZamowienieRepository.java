package pl.agh.edu.targi.zamowienie;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ZamowienieRepository extends JpaRepository<Zamowienie, Long> {

    Optional<Zamowienie> findByNumer(String numer);

    boolean existsByUmowaId(Long umowaId);
}
