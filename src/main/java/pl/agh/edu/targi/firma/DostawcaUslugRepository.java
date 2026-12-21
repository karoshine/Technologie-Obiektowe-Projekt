package pl.agh.edu.targi.firma;

import java.util.List;

public interface DostawcaUslugRepository extends FirmaBaseRepository<DostawcaUslug> {

    List<DostawcaUslug> findByRodzajUslugi(RodzajUslugi rodzajUslugi);
}
