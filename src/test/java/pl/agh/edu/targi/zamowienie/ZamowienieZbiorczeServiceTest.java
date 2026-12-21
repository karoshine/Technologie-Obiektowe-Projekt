package pl.agh.edu.targi.zamowienie;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.test.util.ReflectionTestUtils;
import pl.agh.edu.targi.auth.AktualnyUzytkownik;
import pl.agh.edu.targi.auth.KontekstUzytkownika;
import pl.agh.edu.targi.auth.RolaUzytkownika;
import pl.agh.edu.targi.auth.UprawnieniaService;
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
import pl.agh.edu.targi.umowa.Umowa;
import pl.agh.edu.targi.usluga.JednostkaMiary;
import pl.agh.edu.targi.usluga.PozycjaCennikaUslug;

@ExtendWith(MockitoExtension.class)
class ZamowienieZbiorczeServiceTest {

    private static final LocalDate DATA = LocalDate.of(2027, 4, 1);

    @Mock
    private ZamowienieRepository zamowienieRepository;

    @Mock
    private NaleznoscRepository naleznoscRepository;

    private AktualnyUzytkownik aktualnyUzytkownik;
    private ZamowienieZbiorczeService service;

    @BeforeEach
    void setUp() {
        aktualnyUzytkownik = new AktualnyUzytkownik();
        service = new ZamowienieZbiorczeService(zamowienieRepository, naleznoscRepository,
                new UprawnieniaService(aktualnyUzytkownik));
    }

    @AfterEach
    void tearDown() {
        aktualnyUzytkownik.wyczysc();
    }

    private static Umowa umowa(Long id) {
        Adres adres = new Adres("ul. Długa 1", "30-001", "Kraków");
        FirmaKlient klient = new FirmaKlient("Softex", "1234567890", adres, "Jan Nowak", "hr@softex.pl", "IT");
        BiuroTargow biuro = new BiuroTargow("Biuro Targów", "9876543210", adres, "Anna Kowalska", "biuro@targi.pl");
        Targi targi = new Targi("Targi Pracy 2027", LocalDate.of(2027, 5, 10), LocalDate.of(2027, 5, 12), biuro);
        Umowa umowa = new Umowa("UM/2027/0001", LocalDate.of(2027, 3, 1), klient, biuro, targi);
        ReflectionTestUtils.setField(umowa, "id", id);
        return umowa;
    }

    private static DostawcaUslug dostawca(Long id, RodzajUslugi rodzaj) {
        Adres adres = new Adres("ul. Krótka 2", "30-002", "Kraków");
        DostawcaUslug dostawca = new DostawcaUslug("Dostawca " + id, "555555555" + id, adres, "Piotr Kot",
                "biuro" + id + "@dostawca.pl", rodzaj);
        ReflectionTestUtils.setField(dostawca, "id", id);
        return dostawca;
    }

    private static ZamowienieStoiska stoisko(Long id, DostawcaUslug wykonawca) {
        PozycjaCennika pozycja = new PozycjaCennika(TypStoiska.STOISKO_ZABUDOWANE_PRZEZ_ORGANIZATORA,
                Strefa.PAWILON_CENTRALNY, new BigDecimal("600.00"));
        ZamowienieStoiska stoisko = new ZamowienieStoiska("ZAM/2027/000" + id, DATA, umowa(1L),
                new BigDecimal("24.00"), pozycja, wykonawca);
        ReflectionTestUtils.setField(stoisko, "id", id);
        return stoisko;
    }

    private static ZamowienieUslugi uslugi(Long id, DostawcaUslug wykonawca) {
        PozycjaCennikaUslug pozycja = new PozycjaCennikaUslug("PRAD", "Przyłącze prądu", RodzajUslugi.MEDIA,
                JednostkaMiary.SZT, new BigDecimal("120.00"), false, false, null);
        ZamowienieUslugi zamowienie = new ZamowienieUslugi("ZAM/2027/000" + id, DATA, umowa(1L), pozycja,
                new BigDecimal("3.00"), wykonawca, null);
        ReflectionTestUtils.setField(zamowienie, "id", id);
        return zamowienie;
    }

    @Test
    void findAll_rolaBiuro_zwracaStoiskaIUslugiZTypamiIStatusami() {
        ZamowienieStoiska stoisko = stoisko(1L, dostawca(3L, RodzajUslugi.ZABUDOWA));
        ZamowienieUslugi uslugi = uslugi(2L, dostawca(4L, RodzajUslugi.MEDIA));
        when(zamowienieRepository.findAll(any(Sort.class))).thenReturn(List.of(uslugi, stoisko));
        when(naleznoscRepository.findAll()).thenReturn(List.of(
                new Naleznosc(stoisko, new BigDecimal("14400.00"), DATA.plusDays(14), StatusNaleznosci.OPLACONA),
                new Naleznosc(uslugi, new BigDecimal("360.00"), DATA.plusDays(14), StatusNaleznosci.NIEOPLACONA)));

        List<ZamowienieZbiorczeResponse> wynik = service.findAll(null);

        assertThat(wynik).hasSize(2);
        ZamowienieZbiorczeResponse pierwsze = wynik.get(0);
        assertThat(pierwsze.typ()).isEqualTo("STOISKO");
        assertThat(pierwsze.kwota()).isEqualByComparingTo("14400.00");
        assertThat(pierwsze.statusNaleznosci()).isEqualTo(StatusNaleznosci.OPLACONA);
        assertThat(pierwsze.nazwaKlienta()).isEqualTo("Softex");
        assertThat(pierwsze.rodzajUslugi()).isNull();
        ZamowienieZbiorczeResponse drugie = wynik.get(1);
        assertThat(drugie.typ()).isEqualTo("USLUGA");
        assertThat(drugie.kwota()).isEqualByComparingTo("360.00");
        assertThat(drugie.statusNaleznosci()).isEqualTo(StatusNaleznosci.NIEOPLACONA);
        assertThat(drugie.rodzajUslugi()).isEqualTo(RodzajUslugi.MEDIA);
        assertThat(drugie.opis()).contains("Przyłącze prądu").contains("3");
    }

    @Test
    void findAll_stoiskoBezWykonawcy_zwracaPustegoWykonawce() {
        when(zamowienieRepository.findAll(any(Sort.class))).thenReturn(List.of(stoisko(1L, null)));
        when(naleznoscRepository.findAll()).thenReturn(List.of());

        List<ZamowienieZbiorczeResponse> wynik = service.findAll(null);

        assertThat(wynik).hasSize(1);
        assertThat(wynik.getFirst().wykonawcaId()).isNull();
        assertThat(wynik.getFirst().nazwaWykonawcy()).isNull();
        assertThat(wynik.getFirst().statusNaleznosci()).isNull();
    }

    @Test
    void findAll_rolaKsiegowosc_widziWszystkieZamowienia() {
        aktualnyUzytkownik.ustaw(new KontekstUzytkownika(RolaUzytkownika.KSIEGOWOSC, null));
        when(zamowienieRepository.findAll(any(Sort.class)))
                .thenReturn(List.of(stoisko(1L, null), uslugi(2L, dostawca(4L, RodzajUslugi.MEDIA))));
        when(naleznoscRepository.findAll()).thenReturn(List.of());

        assertThat(service.findAll(null)).hasSize(2);
    }

    @Test
    void findAll_rolaDostawca_widziTylkoWlasneZamowieniaBezNaleznosci() {
        aktualnyUzytkownik.ustaw(new KontekstUzytkownika(RolaUzytkownika.DOSTAWCA, 4L));
        when(zamowienieRepository.findAll(any(Sort.class))).thenReturn(List.of(
                stoisko(1L, dostawca(3L, RodzajUslugi.ZABUDOWA)),
                uslugi(2L, dostawca(4L, RodzajUslugi.MEDIA)),
                stoisko(3L, null)));

        List<ZamowienieZbiorczeResponse> wynik = service.findAll(null);

        assertThat(wynik).hasSize(1);
        assertThat(wynik.getFirst().id()).isEqualTo(2L);
        assertThat(wynik.getFirst().wykonawcaId()).isEqualTo(4L);
        assertThat(wynik.getFirst().statusNaleznosci()).isNull();
        verify(naleznoscRepository, never()).findAll();
    }

    @Test
    void findAll_zUmowaId_pobieraZamowieniaTylkoTejUmowy() {
        when(zamowienieRepository.findByUmowaId(1L)).thenReturn(List.of(stoisko(1L, null)));
        when(naleznoscRepository.findAll()).thenReturn(List.of());

        List<ZamowienieZbiorczeResponse> wynik = service.findAll(1L);

        assertThat(wynik).hasSize(1);
        assertThat(wynik.getFirst().umowaId()).isEqualTo(1L);
        verify(zamowienieRepository, never()).findAll(any(Sort.class));
    }
}
