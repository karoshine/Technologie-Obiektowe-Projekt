package pl.agh.edu.targi;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import jakarta.persistence.EntityManager;
import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import pl.agh.edu.targi.cennik.PozycjaCennika;
import pl.agh.edu.targi.cennik.Strefa;
import pl.agh.edu.targi.cennik.TypStoiska;
import pl.agh.edu.targi.firma.Adres;
import pl.agh.edu.targi.firma.BiuroTargow;
import pl.agh.edu.targi.firma.DostawcaUslug;
import pl.agh.edu.targi.firma.FirmaKlient;
import pl.agh.edu.targi.firma.RodzajUslugi;
import pl.agh.edu.targi.naleznosc.Naleznosc;
import pl.agh.edu.targi.naleznosc.NaleznoscRepository;
import pl.agh.edu.targi.naleznosc.StatusNaleznosci;
import pl.agh.edu.targi.targi.Targi;
import pl.agh.edu.targi.targi.TargiRepository;
import pl.agh.edu.targi.umowa.Umowa;
import pl.agh.edu.targi.umowa.UmowaRepository;
import pl.agh.edu.targi.zamowienie.Zamowienie;
import pl.agh.edu.targi.zamowienie.ZamowienieRepository;
import pl.agh.edu.targi.zamowienie.ZamowienieStoiska;
import pl.agh.edu.targi.zamowienie.ZamowienieStoiskaRepository;

@DataJpaTest
class ModelDomenyTest {

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private TargiRepository targiRepository;

    @Autowired
    private UmowaRepository umowaRepository;

    @Autowired
    private ZamowienieRepository zamowienieRepository;

    @Autowired
    private ZamowienieStoiskaRepository zamowienieStoiskaRepository;

    @Autowired
    private NaleznoscRepository naleznoscRepository;

    private BiuroTargow biuro;
    private FirmaKlient klient;
    private DostawcaUslug dostawca;
    private PozycjaCennika pozycja;
    private Umowa umowa;
    private ZamowienieStoiska zamowienie;

    @BeforeEach
    void zapiszPelnyGrafObiektow() {
        Adres adres = new Adres("ul. Targowa 5", "31-100", "Kraków");
        biuro = new BiuroTargow("Biuro Targów Kraków", "1111111111", adres, "Ewa Lis", "biuro@targi.pl");
        klient = new FirmaKlient("Softex", "2222222222", adres, "Jan Nowak", "hr@softex.pl", "IT");
        dostawca = new DostawcaUslug("Budex", "3333333333", adres, "Anna Kowalska", "biuro@budex.pl",
                RodzajUslugi.ZABUDOWA);
        pozycja = new PozycjaCennika(TypStoiska.STOISKO_ZABUDOWANE_PRZEZ_ORGANIZATORA, Strefa.PAWILON_CENTRALNY,
                new BigDecimal("600.00"));
        Targi targi = new Targi("Targi Pracy 2027", LocalDate.of(2027, 4, 10), LocalDate.of(2027, 4, 12), biuro);
        umowa = new Umowa("UM/2027/0001", LocalDate.of(2027, 3, 1), klient, biuro, targi);
        zamowienie = new ZamowienieStoiska("ZAM/2027/0001", LocalDate.of(2027, 3, 2), umowa,
                new BigDecimal("24"), pozycja, dostawca);
        Naleznosc naleznosc = new Naleznosc(zamowienie, zamowienie.obliczKwote(), LocalDate.of(2027, 3, 16),
                StatusNaleznosci.NIEOPLACONA);

        for (Object encja : new Object[] {biuro, klient, dostawca, pozycja, targi, umowa, zamowienie, naleznosc}) {
            entityManager.persist(encja);
        }
        entityManager.flush();
        entityManager.clear();
    }

    @Test
    void zapytaniaOPowiazania_znajdujaZapisaneRelacje() {
        assertThat(targiRepository.existsByBiuroId(biuro.getId())).isTrue();
        assertThat(umowaRepository.existsByKlientId(klient.getId())).isTrue();
        assertThat(umowaRepository.existsByBiuroId(biuro.getId())).isTrue();
        assertThat(zamowienieRepository.existsByUmowaId(umowa.getId())).isTrue();
        assertThat(zamowienieStoiskaRepository.existsByPozycjaCennikaId(pozycja.getId())).isTrue();
        assertThat(zamowienieStoiskaRepository.existsByWykonawcaId(dostawca.getId())).isTrue();
        assertThat(naleznoscRepository.findByStatus(StatusNaleznosci.NIEOPLACONA)).hasSize(1);
    }

    @Test
    void odczytPrzezTypBazowy_zwracaZamowienieStoiskaZPoprawnaKwota() {
        Zamowienie odczytane = zamowienieRepository.findByNumer("ZAM/2027/0001").orElseThrow();

        assertThat(odczytane).isInstanceOf(ZamowienieStoiska.class);
        assertThat(odczytane.obliczKwote()).isEqualTo(new BigDecimal("14400.00"));
        assertThat(naleznoscRepository.findByZamowienieNumer("ZAM/2027/0001"))
                .get()
                .extracting(Naleznosc::getKwota)
                .isEqualTo(new BigDecimal("14400.00"));
        assertThat(umowaRepository.findByNumer("UM/2027/0001").orElseThrow().getZamowienia()).hasSize(1);
    }

    @Test
    void drugaNaleznoscDlaTegoSamegoZamowienia_rzucaWyjatek() {
        Zamowienie zapisane = zamowienieRepository.findById(zamowienie.getId()).orElseThrow();
        Naleznosc druga = new Naleznosc(zapisane, new BigDecimal("1.00"), LocalDate.of(2027, 3, 16),
                StatusNaleznosci.NIEOPLACONA);

        assertThatThrownBy(() -> naleznoscRepository.saveAndFlush(druga))
                .isInstanceOf(DataIntegrityViolationException.class);
    }
}
