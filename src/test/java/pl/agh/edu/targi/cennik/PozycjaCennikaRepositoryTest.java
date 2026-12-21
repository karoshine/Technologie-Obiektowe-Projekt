package pl.agh.edu.targi.cennik;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

@DataJpaTest
class PozycjaCennikaRepositoryTest {

    @Autowired
    private PozycjaCennikaRepository repository;

    @Test
    void save_duplikatParyTypIStrefa_rzucaWyjatek() {
        repository.saveAndFlush(new PozycjaCennika(TypStoiska.POWIERZCHNIA_POD_WLASNA_ZABUDOWE,
                Strefa.PAWILON_CENTRALNY, new BigDecimal("400.00")));
        PozycjaCennika duplikat = new PozycjaCennika(TypStoiska.POWIERZCHNIA_POD_WLASNA_ZABUDOWE,
                Strefa.PAWILON_CENTRALNY, new BigDecimal("500.00"));

        assertThatThrownBy(() -> repository.saveAndFlush(duplikat))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void save_tenSamTypWInnejStrefie_zapisujeObie() {
        repository.saveAndFlush(new PozycjaCennika(TypStoiska.POWIERZCHNIA_POD_WLASNA_ZABUDOWE,
                Strefa.PAWILON_CENTRALNY, new BigDecimal("400.00")));
        repository.saveAndFlush(new PozycjaCennika(TypStoiska.POWIERZCHNIA_POD_WLASNA_ZABUDOWE,
                Strefa.PAWILON_BOCZNY, new BigDecimal("300.00")));

        assertThat(repository.count()).isEqualTo(2);
    }

    @Test
    void findByTypStoiskaAndStrefa_istniejacaPara_zwracaPozycje() {
        repository.saveAndFlush(new PozycjaCennika(TypStoiska.STOISKO_ZABUDOWANE_PRZEZ_ORGANIZATORA,
                Strefa.TEREN_ZEWNETRZNY, new BigDecimal("250.00")));

        assertThat(repository.findByTypStoiskaAndStrefa(TypStoiska.STOISKO_ZABUDOWANE_PRZEZ_ORGANIZATORA,
                Strefa.TEREN_ZEWNETRZNY))
                .get()
                .extracting(PozycjaCennika::getCenaZaM2)
                .isEqualTo(new BigDecimal("250.00"));
    }
}
