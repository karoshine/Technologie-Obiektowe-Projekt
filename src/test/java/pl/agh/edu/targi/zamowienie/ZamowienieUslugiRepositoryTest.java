package pl.agh.edu.targi.zamowienie;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import pl.agh.edu.targi.cennik.PozycjaCennika;
import pl.agh.edu.targi.cennik.PozycjaCennikaRepository;
import pl.agh.edu.targi.cennik.Strefa;
import pl.agh.edu.targi.cennik.TypStoiska;
import pl.agh.edu.targi.firma.Adres;
import pl.agh.edu.targi.firma.BiuroTargow;
import pl.agh.edu.targi.firma.BiuroTargowRepository;
import pl.agh.edu.targi.firma.DostawcaUslug;
import pl.agh.edu.targi.firma.DostawcaUslugRepository;
import pl.agh.edu.targi.firma.FirmaKlient;
import pl.agh.edu.targi.firma.FirmaKlientRepository;
import pl.agh.edu.targi.firma.RodzajUslugi;
import pl.agh.edu.targi.targi.Targi;
import pl.agh.edu.targi.targi.TargiRepository;
import pl.agh.edu.targi.umowa.Umowa;
import pl.agh.edu.targi.umowa.UmowaRepository;
import pl.agh.edu.targi.usluga.JednostkaMiary;
import pl.agh.edu.targi.usluga.PozycjaCennikaUslug;
import pl.agh.edu.targi.usluga.PozycjaCennikaUslugRepository;

@DataJpaTest
class ZamowienieUslugiRepositoryTest {

    @Autowired
    private BiuroTargowRepository biuroRepository;

    @Autowired
    private FirmaKlientRepository klientRepository;

    @Autowired
    private DostawcaUslugRepository dostawcaRepository;

    @Autowired
    private TargiRepository targiRepository;

    @Autowired
    private UmowaRepository umowaRepository;

    @Autowired
    private PozycjaCennikaRepository cennikStoiskRepository;

    @Autowired
    private PozycjaCennikaUslugRepository cennikUslugRepository;

    @Autowired
    private ZamowienieStoiskaRepository zamowienieStoiskaRepository;

    @Autowired
    private ZamowienieUslugiRepository zamowienieUslugiRepository;

    @Autowired
    private ZamowienieRepository zamowienieRepository;

    private Umowa umowa;
    private DostawcaUslug dostawcaZabudowy;
    private DostawcaUslug dostawcaParkingu;
    private PozycjaCennikaUslug pozycjaParkingu;

    @BeforeEach
    void setUp() {
        Adres adres = new Adres("ul. Targowa 1", "30-059", "Kraków");
        BiuroTargow biuro = biuroRepository.save(new BiuroTargow(
                "Targi Kraków", "1111111111", adres, "Jan Nowak", "biuro@targi.pl"));
        FirmaKlient klient = klientRepository.save(new FirmaKlient(
                "SoftCorp", "2222222222", adres, "Anna Kowalska", "kontakt@softcorp.pl", "IT"));
        dostawcaZabudowy = dostawcaRepository.save(new DostawcaUslug(
                "ExpoBuild", "3333333333", adres, "Piotr Wiśniewski", "expo@build.pl", RodzajUslugi.ZABUDOWA));
        dostawcaParkingu = dostawcaRepository.save(new DostawcaUslug(
                "ParkExpo", "4444444444", adres, "Marek Zieliński", "park@expo.pl", RodzajUslugi.PARKING));

        Targi targi = targiRepository.save(new Targi(
                "Targi Pracy IT 2027", LocalDate.of(2027, 4, 10), LocalDate.of(2027, 4, 12), biuro));
        umowa = umowaRepository.save(new Umowa(
                "UM/2027/0001", LocalDate.of(2027, 2, 15), klient, biuro, targi));

        PozycjaCennika stoiskoZabudowane = cennikStoiskRepository.save(new PozycjaCennika(
                TypStoiska.STOISKO_ZABUDOWANE_PRZEZ_ORGANIZATORA, Strefa.PAWILON_CENTRALNY, new BigDecimal("750.00")));
        zamowienieStoiskaRepository.save(new ZamowienieStoiska(
                "ZAM/2027/0001", LocalDate.of(2027, 2, 16), umowa,
                new BigDecimal("18.00"), stoiskoZabudowane, dostawcaZabudowy));

        pozycjaParkingu = cennikUslugRepository.save(new PozycjaCennikaUslug(
                "PARKING", "Miejsce parkingowe", RodzajUslugi.PARKING, JednostkaMiary.SZT,
                new BigDecimal("120.00"), false, true, "Numery rejestracyjne pojazdów"));
    }

    @Test
    void polimorficzneZapytaniaZamowienIORozszerzoneRepozytoria_dzialajaPoprawnie() {
        zamowienieUslugiRepository.saveAndFlush(new ZamowienieUslugi(
                "ZAM/2027/0002", LocalDate.of(2027, 2, 18), umowa,
                pozycjaParkingu, new BigDecimal("2.00"), dostawcaParkingu, "KR 111AA, KR 222BB"));

        assertThat(zamowienieRepository.findByUmowaId(umowa.getId()))
                .hasSize(2)
                .extracting(Zamowienie::obliczKwote)
                .containsExactlyInAnyOrder(new BigDecimal("13500.00"), new BigDecimal("240.00"));

        assertThat(zamowienieUslugiRepository.existsByPozycjaCennikaUslugId(pozycjaParkingu.getId())).isTrue();
        assertThat(zamowienieUslugiRepository.existsByWykonawcaId(dostawcaParkingu.getId())).isTrue();
        assertThat(zamowienieUslugiRepository.findByWykonawcaId(dostawcaParkingu.getId())).hasSize(1);
        assertThat(zamowienieUslugiRepository.findByUmowaId(umowa.getId())).hasSize(1);

        assertThat(zamowienieStoiskaRepository.existsByUmowaId(umowa.getId())).isTrue();
        assertThat(zamowienieStoiskaRepository.existsByUmowaIdAndPozycjaCennikaTypStoiska(
                umowa.getId(), TypStoiska.STOISKO_ZABUDOWANE_PRZEZ_ORGANIZATORA)).isTrue();
        assertThat(zamowienieStoiskaRepository.existsByUmowaIdAndPozycjaCennikaTypStoiska(
                umowa.getId(), TypStoiska.POWIERZCHNIA_POD_WLASNA_ZABUDOWE)).isFalse();
        assertThat(zamowienieStoiskaRepository.findByWykonawcaId(dostawcaZabudowy.getId())).hasSize(1);
        assertThat(zamowienieStoiskaRepository.findByUmowaId(umowa.getId())).hasSize(1);

        assertThat(dostawcaRepository.findByRodzajUslugi(RodzajUslugi.PARKING))
                .extracting(DostawcaUslug::getNazwa)
                .containsExactly("ParkExpo");
    }
}
