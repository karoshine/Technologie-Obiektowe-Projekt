package pl.agh.edu.targi.firma;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.EntityManager;
import jakarta.validation.ConstraintViolationException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

@DataJpaTest
class FirmaRepositoryTest {

    private static final Adres ADRES = new Adres("ul. Długa 1", "30-001", "Kraków");

    @Autowired
    private FirmaRepository firmaRepository;

    @Autowired
    private FirmaKlientRepository klientRepository;

    @Autowired
    private DostawcaUslugRepository dostawcaRepository;

    @Autowired
    private EntityManager entityManager;

    @Test
    void save_klientZAdresem_odczytZwracaTeSameDane() {
        FirmaKlient klient = new FirmaKlient("Softex", "1234567890", ADRES, "Jan Nowak", "hr@softex.pl", "IT");
        klientRepository.saveAndFlush(klient);
        entityManager.clear();

        FirmaKlient odczytany = klientRepository.findByNip("1234567890").orElseThrow();

        assertThat(odczytany.getId()).isNotNull();
        assertThat(odczytany.getNazwa()).isEqualTo("Softex");
        assertThat(odczytany.getAdres()).isEqualTo(ADRES);
        assertThat(odczytany.getBranza()).isEqualTo("IT");
    }

    @Test
    void save_nipZajetyPrzezInnyTypFirmy_rzucaWyjatek() {
        klientRepository.saveAndFlush(
                new FirmaKlient("Softex", "1234567890", ADRES, "Jan Nowak", "hr@softex.pl", "IT"));
        DostawcaUslug dostawca = new DostawcaUslug("Budex", "1234567890", ADRES, "Anna Kowalska",
                "biuro@budex.pl", RodzajUslugi.ZABUDOWA);

        assertThatThrownBy(() -> dostawcaRepository.saveAndFlush(dostawca))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void existsByNip_szukaWCalejHierarchii() {
        dostawcaRepository.saveAndFlush(new DostawcaUslug("Budex", "9876543210", ADRES, "Anna Kowalska",
                "biuro@budex.pl", RodzajUslugi.ZABUDOWA));

        assertThat(firmaRepository.existsByNip("9876543210")).isTrue();
        assertThat(firmaRepository.existsByNip("0000000000")).isFalse();
    }

    @Test
    void save_niepoprawnyKodPocztowy_rzucaBladWalidacji() {
        Adres zlyAdres = new Adres("ul. Długa 1", "30001", "Kraków");
        FirmaKlient klient = new FirmaKlient("Softex", "1234567890", zlyAdres, "Jan Nowak", "hr@softex.pl", "IT");

        assertThatThrownBy(() -> klientRepository.saveAndFlush(klient))
                .isInstanceOf(ConstraintViolationException.class)
                .hasMessageContaining("kodPocztowy");
    }
}
