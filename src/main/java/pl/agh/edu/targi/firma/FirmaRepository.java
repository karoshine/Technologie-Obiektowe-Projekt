package pl.agh.edu.targi.firma;

import org.springframework.data.jpa.repository.JpaRepository;

public interface FirmaRepository extends JpaRepository<Firma, Long> {

    boolean existsByNip(String nip);

    boolean existsByNipAndIdNot(String nip, Long id);
}
