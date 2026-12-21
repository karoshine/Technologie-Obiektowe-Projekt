package pl.agh.edu.targi.usluga;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import pl.agh.edu.targi.firma.RodzajUslugi;

@DataJpaTest
class PozycjaCennikaUslugRepositoryTest {

    @Autowired
    private PozycjaCennikaUslugRepository repository;

    @Test
    void save_duplikatKodu_rzucaWyjatek() {
        repository.saveAndFlush(new PozycjaCennikaUslug(
                "PRAD", "Przyłącze prądu", RodzajUslugi.MEDIA, JednostkaMiary.SZT,
                new BigDecimal("350.00"), false, false, null));
        PozycjaCennikaUslug duplikat = new PozycjaCennikaUslug(
                "PRAD", "Inne przyłącze", RodzajUslugi.MEDIA, JednostkaMiary.SZT,
                new BigDecimal("400.00"), false, false, null);

        assertThatThrownBy(() -> repository.saveAndFlush(duplikat))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void findByKod_istniejacyKod_zwracaPozycje() {
        repository.saveAndFlush(new PozycjaCennikaUslug(
                "PARKING", "Miejsce parkingowe", RodzajUslugi.PARKING, JednostkaMiary.SZT,
                new BigDecimal("120.00"), false, true, "Numery rejestracyjne aut"));

        assertThat(repository.findByKod("PARKING"))
                .get()
                .extracting(PozycjaCennikaUslug::getNazwa, PozycjaCennikaUslug::isWymagaSzczegolow)
                .containsExactly("Miejsce parkingowe", true);
    }

    @Test
    void findByRodzajUslugiIWymagaZabudowy_filtrujePoprawnie() {
        repository.saveAndFlush(new PozycjaCennikaUslug(
                "BANER", "Baner reklamowy", RodzajUslugi.PLASTYK, JednostkaMiary.M,
                new BigDecimal("200.00"), false, false, null));
        repository.saveAndFlush(new PozycjaCennikaUslug(
                "FRYZ", "Fryz z nazwą firmy", RodzajUslugi.PLASTYK, JednostkaMiary.M2,
                new BigDecimal("180.00"), true, false, null));
        repository.saveAndFlush(new PozycjaCennikaUslug(
                "KRZESELKO", "Krzesełko targowe", RodzajUslugi.ZABUDOWA, JednostkaMiary.SZT,
                new BigDecimal("60.00"), true, false, null));

        assertThat(repository.findByRodzajUslugi(RodzajUslugi.PLASTYK)).hasSize(2);
        assertThat(repository.findByWymagaZabudowyOrganizatora(true))
                .extracting(PozycjaCennikaUslug::getKod)
                .containsExactlyInAnyOrder("FRYZ", "KRZESELKO");
    }
}
