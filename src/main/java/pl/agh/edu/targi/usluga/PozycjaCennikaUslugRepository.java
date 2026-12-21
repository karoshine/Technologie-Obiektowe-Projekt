package pl.agh.edu.targi.usluga;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import pl.agh.edu.targi.firma.RodzajUslugi;

public interface PozycjaCennikaUslugRepository extends JpaRepository<PozycjaCennikaUslug, Long> {

    Optional<PozycjaCennikaUslug> findByKod(String kod);

    List<PozycjaCennikaUslug> findByRodzajUslugi(RodzajUslugi rodzajUslugi);

    List<PozycjaCennikaUslug> findByWymagaZabudowyOrganizatora(boolean wymagaZabudowyOrganizatora);
}
