package pl.agh.edu.targi.firma;

import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.NoRepositoryBean;

@NoRepositoryBean
public interface FirmaBaseRepository<T extends Firma> extends JpaRepository<T, Long> {

    Optional<T> findByNip(String nip);
}
