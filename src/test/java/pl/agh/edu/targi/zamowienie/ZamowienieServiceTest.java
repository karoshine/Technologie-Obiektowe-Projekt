package pl.agh.edu.targi.zamowienie;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.test.util.ReflectionTestUtils;
import pl.agh.edu.targi.auth.AktualnyUzytkownik;
import pl.agh.edu.targi.auth.KontekstUzytkownika;
import pl.agh.edu.targi.auth.RolaUzytkownika;
import pl.agh.edu.targi.auth.UprawnieniaService;
import pl.agh.edu.targi.cennik.PozycjaCennika;
import pl.agh.edu.targi.cennik.PozycjaCennikaRepository;
import pl.agh.edu.targi.cennik.Strefa;
import pl.agh.edu.targi.cennik.TypStoiska;
import pl.agh.edu.targi.common.BusinessRuleException;
import pl.agh.edu.targi.common.ForbiddenException;
import pl.agh.edu.targi.common.NotFoundException;
import pl.agh.edu.targi.firma.Adres;
import pl.agh.edu.targi.firma.BiuroTargow;
import pl.agh.edu.targi.firma.DostawcaUslug;
import pl.agh.edu.targi.firma.DostawcaUslugRepository;
import pl.agh.edu.targi.firma.FirmaKlient;
import pl.agh.edu.targi.firma.RodzajUslugi;
import pl.agh.edu.targi.naleznosc.Naleznosc;
import pl.agh.edu.targi.naleznosc.NaleznoscRepository;
import pl.agh.edu.targi.naleznosc.StatusNaleznosci;
import pl.agh.edu.targi.targi.Targi;
import pl.agh.edu.targi.umowa.Umowa;
import pl.agh.edu.targi.umowa.UmowaRepository;

@ExtendWith(MockitoExtension.class)
class ZamowienieServiceTest {

    private static final LocalDate DATA_ZLOZENIA = LocalDate.of(2027, 4, 1);

    @Mock
    private ZamowienieStoiskaRepository zamowienieStoiskaRepository;

    @Mock
    private ZamowienieRepository zamowienieRepository;

    @Mock
    private UmowaRepository umowaRepository;

    @Mock
    private PozycjaCennikaRepository pozycjaCennikaRepository;

    @Mock
    private DostawcaUslugRepository dostawcaUslugRepository;

    @Mock
    private NaleznoscRepository naleznoscRepository;

    @Mock
    private NumerZamowieniaGenerator numerGenerator;

    private AktualnyUzytkownik aktualnyUzytkownik;
    private ZamowienieStoiskaService service;

    @BeforeEach
    void setUp() {
        aktualnyUzytkownik = new AktualnyUzytkownik();
        service = new ZamowienieStoiskaService(
                zamowienieStoiskaRepository,
                zamowienieRepository,
                umowaRepository,
                pozycjaCennikaRepository,
                dostawcaUslugRepository,
                naleznoscRepository,
                numerGenerator,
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

    private static PozycjaCennika pozycja(Long id, TypStoiska typ, BigDecimal cena) {
        PozycjaCennika pozycja = new PozycjaCennika(typ, Strefa.PAWILON_CENTRALNY, cena);
        ReflectionTestUtils.setField(pozycja, "id", id);
        return pozycja;
    }

    private static DostawcaUslug dostawca(Long id) {
        Adres adres = new Adres("ul. Krótka 2", "30-002", "Kraków");
        DostawcaUslug dostawca = new DostawcaUslug("ExpoBud", "5555555555", adres, "Piotr Kot", "biuro@expobud.pl",
                RodzajUslugi.ZABUDOWA);
        ReflectionTestUtils.setField(dostawca, "id", id);
        return dostawca;
    }

    @Test
    void create_stoiskoZabudowaneBezWykonawcy_rzucaBusinessRuleException() {
        when(numerGenerator.nastepnyNumer(DATA_ZLOZENIA)).thenReturn("ZAM/2027/0001");
        when(umowaRepository.findById(1L)).thenReturn(Optional.of(umowa(1L)));
        when(pozycjaCennikaRepository.findById(2L))
                .thenReturn(Optional.of(pozycja(2L, TypStoiska.STOISKO_ZABUDOWANE_PRZEZ_ORGANIZATORA,
                        new BigDecimal("600.00"))));

        ZamowienieStoiskaRequest request = new ZamowienieStoiskaRequest(
                DATA_ZLOZENIA, 1L, new BigDecimal("24.00"), 2L, null);

        assertThatThrownBy(() -> service.create(request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("wykonawcy");
        verify(zamowienieStoiskaRepository, never()).save(any());
        verify(naleznoscRepository, never()).save(any());
    }

    @Test
    void create_stoiskoZabudowaneZWykonawcaInnejUslugi_rzucaBusinessRuleException() {
        Adres adres = new Adres("ul. Krótka 2", "30-002", "Kraków");
        DostawcaUslug dostawcaMediow = new DostawcaUslug("ElektroMedia", "4444444444", adres, "Marek Kowal",
                "kontakt@elektromedia.pl", RodzajUslugi.MEDIA);
        ReflectionTestUtils.setField(dostawcaMediow, "id", 4L);

        when(numerGenerator.nastepnyNumer(DATA_ZLOZENIA)).thenReturn("ZAM/2027/0001");
        when(umowaRepository.findById(1L)).thenReturn(Optional.of(umowa(1L)));
        when(pozycjaCennikaRepository.findById(2L))
                .thenReturn(Optional.of(pozycja(2L, TypStoiska.STOISKO_ZABUDOWANE_PRZEZ_ORGANIZATORA,
                        new BigDecimal("600.00"))));
        when(dostawcaUslugRepository.findById(4L)).thenReturn(Optional.of(dostawcaMediow));

        ZamowienieStoiskaRequest request = new ZamowienieStoiskaRequest(
                DATA_ZLOZENIA, 1L, new BigDecimal("24.00"), 2L, 4L);

        assertThatThrownBy(() -> service.create(request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("ZABUDOWA");
        verify(zamowienieStoiskaRepository, never()).save(any());
        verify(naleznoscRepository, never()).save(any());
    }

    @Test
    void create_wlasnaZabudowaZWykonawca_rzucaBusinessRuleException() {
        when(numerGenerator.nastepnyNumer(DATA_ZLOZENIA)).thenReturn("ZAM/2027/0001");
        when(umowaRepository.findById(1L)).thenReturn(Optional.of(umowa(1L)));
        when(pozycjaCennikaRepository.findById(2L))
                .thenReturn(Optional.of(pozycja(2L, TypStoiska.POWIERZCHNIA_POD_WLASNA_ZABUDOWE,
                        new BigDecimal("400.00"))));

        ZamowienieStoiskaRequest request = new ZamowienieStoiskaRequest(
                DATA_ZLOZENIA, 1L, new BigDecimal("20.00"), 2L, 3L);

        assertThatThrownBy(() -> service.create(request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("własną zabudowę");
        verify(zamowienieStoiskaRepository, never()).save(any());
    }

    @Test
    void create_poprawneZamowienie_tworzyNaleznoscZPoprawnaKwotaITerminem() {
        Umowa umowa = umowa(1L);
        PozycjaCennika pozycja = pozycja(2L, TypStoiska.STOISKO_ZABUDOWANE_PRZEZ_ORGANIZATORA,
                new BigDecimal("600.00"));
        DostawcaUslug wykonawca = dostawca(3L);

        when(numerGenerator.nastepnyNumer(DATA_ZLOZENIA)).thenReturn("ZAM/2027/0001");
        when(umowaRepository.findById(1L)).thenReturn(Optional.of(umowa));
        when(pozycjaCennikaRepository.findById(2L)).thenReturn(Optional.of(pozycja));
        when(dostawcaUslugRepository.findById(3L)).thenReturn(Optional.of(wykonawca));
        when(zamowienieStoiskaRepository.save(any(ZamowienieStoiska.class))).thenAnswer(wywolanie -> {
            ZamowienieStoiska z = wywolanie.getArgument(0);
            ReflectionTestUtils.setField(z, "id", 10L);
            return z;
        });

        ZamowienieStoiskaRequest request = new ZamowienieStoiskaRequest(
                DATA_ZLOZENIA, 1L, new BigDecimal("24.00"), 2L, 3L);

        ZamowienieStoiskaResponse wynik = service.create(request);

        assertThat(wynik.id()).isEqualTo(10L);
        assertThat(wynik.numer()).isEqualTo("ZAM/2027/0001");
        assertThat(wynik.kwota()).isEqualByComparingTo("14400.00");
        assertThat(wynik.wykonawcaId()).isEqualTo(3L);

        ArgumentCaptor<Naleznosc> captor = ArgumentCaptor.forClass(Naleznosc.class);
        verify(naleznoscRepository).save(captor.capture());
        Naleznosc naleznosc = captor.getValue();
        assertThat(naleznosc.getKwota()).isEqualByComparingTo("14400.00");
        assertThat(naleznosc.getTerminPlatnosci()).isEqualTo(DATA_ZLOZENIA.plusDays(14));
        assertThat(naleznosc.getStatus()).isEqualTo(StatusNaleznosci.NIEOPLACONA);
    }

    @Test
    void update_naleznoscOplacona_rzucaBusinessRuleException() {
        Umowa umowa = umowa(1L);
        PozycjaCennika pozycja = pozycja(2L, TypStoiska.POWIERZCHNIA_POD_WLASNA_ZABUDOWE, new BigDecimal("400.00"));
        ZamowienieStoiska istniejace = new ZamowienieStoiska("ZAM/2027/0001", DATA_ZLOZENIA, umowa,
                new BigDecimal("10.00"), pozycja, null);
        ReflectionTestUtils.setField(istniejace, "id", 10L);
        Naleznosc oplacona = new Naleznosc(istniejace, new BigDecimal("4000.00"), DATA_ZLOZENIA.plusDays(14),
                StatusNaleznosci.OPLACONA);

        when(zamowienieStoiskaRepository.findById(10L)).thenReturn(Optional.of(istniejace));
        when(naleznoscRepository.findByZamowienieId(10L)).thenReturn(Optional.of(oplacona));

        ZamowienieStoiskaRequest zmiana = new ZamowienieStoiskaRequest(
                DATA_ZLOZENIA, 1L, new BigDecimal("15.00"), 2L, null);

        assertThatThrownBy(() -> service.update(10L, zmiana))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("opłaconą należnością");
    }

    @Test
    void update_naleznoscNieoplacona_przeliczaKwoteNaleznosci() {
        Umowa umowa = umowa(1L);
        PozycjaCennika pozycja = pozycja(2L, TypStoiska.POWIERZCHNIA_POD_WLASNA_ZABUDOWE, new BigDecimal("400.00"));
        ZamowienieStoiska istniejace = new ZamowienieStoiska("ZAM/2027/0001", DATA_ZLOZENIA, umowa,
                new BigDecimal("10.00"), pozycja, null);
        ReflectionTestUtils.setField(istniejace, "id", 10L);
        Naleznosc nieoplacona = new Naleznosc(istniejace, new BigDecimal("4000.00"), DATA_ZLOZENIA.plusDays(14),
                StatusNaleznosci.NIEOPLACONA);

        when(zamowienieStoiskaRepository.findById(10L)).thenReturn(Optional.of(istniejace));
        when(naleznoscRepository.findByZamowienieId(10L)).thenReturn(Optional.of(nieoplacona));
        when(umowaRepository.findById(1L)).thenReturn(Optional.of(umowa));
        when(pozycjaCennikaRepository.findById(2L)).thenReturn(Optional.of(pozycja));

        ZamowienieStoiskaRequest zmiana = new ZamowienieStoiskaRequest(
                DATA_ZLOZENIA, 1L, new BigDecimal("15.00"), 2L, null);

        ZamowienieStoiskaResponse wynik = service.update(10L, zmiana);

        assertThat(wynik.kwota()).isEqualByComparingTo("6000.00");
        assertThat(nieoplacona.getKwota()).isEqualByComparingTo("6000.00");
    }

    @Test
    void delete_naleznoscNieoplacona_usuwaNaleznoscIZamowienie() {
        Umowa umowa = umowa(1L);
        PozycjaCennika pozycja = pozycja(2L, TypStoiska.POWIERZCHNIA_POD_WLASNA_ZABUDOWE, new BigDecimal("400.00"));
        ZamowienieStoiska istniejace = new ZamowienieStoiska("ZAM/2027/0001", DATA_ZLOZENIA, umowa,
                new BigDecimal("10.00"), pozycja, null);
        ReflectionTestUtils.setField(istniejace, "id", 10L);
        Naleznosc nieoplacona = new Naleznosc(istniejace, new BigDecimal("4000.00"), DATA_ZLOZENIA.plusDays(14),
                StatusNaleznosci.NIEOPLACONA);

        when(zamowienieStoiskaRepository.findById(10L)).thenReturn(Optional.of(istniejace));
        when(naleznoscRepository.findByZamowienieId(10L)).thenReturn(Optional.of(nieoplacona));

        service.delete(10L);

        verify(naleznoscRepository).delete(nieoplacona);
        verify(zamowienieStoiskaRepository).delete(istniejace);
    }

    @Test
    void delete_naleznoscOplacona_rzucaBusinessRuleException() {
        Umowa umowa = umowa(1L);
        PozycjaCennika pozycja = pozycja(2L, TypStoiska.POWIERZCHNIA_POD_WLASNA_ZABUDOWE, new BigDecimal("400.00"));
        ZamowienieStoiska istniejace = new ZamowienieStoiska("ZAM/2027/0001", DATA_ZLOZENIA, umowa,
                new BigDecimal("10.00"), pozycja, null);
        ReflectionTestUtils.setField(istniejace, "id", 10L);
        Naleznosc oplacona = new Naleznosc(istniejace, new BigDecimal("4000.00"), DATA_ZLOZENIA.plusDays(14),
                StatusNaleznosci.OPLACONA);

        when(zamowienieStoiskaRepository.findById(10L)).thenReturn(Optional.of(istniejace));
        when(naleznoscRepository.findByZamowienieId(10L)).thenReturn(Optional.of(oplacona));

        assertThatThrownBy(() -> service.delete(10L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("opłaconą należnością");
        verify(naleznoscRepository, never()).delete(any());
        verify(zamowienieStoiskaRepository, never()).delete(any());
    }

    @Test
    void findById_nieistniejaceId_rzucaNotFoundException() {
        when(zamowienieStoiskaRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(99L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Nie znaleziono: Zamówienie stoiska o id 99");
    }

    @Test
    void findAll_rolaDostawca_zwracaTylkoWlasneZamowienia() {
        Umowa umowa = umowa(1L);
        PozycjaCennika pozycja = pozycja(2L, TypStoiska.STOISKO_ZABUDOWANE_PRZEZ_ORGANIZATORA,
                new BigDecimal("600.00"));
        ZamowienieStoiska wlasne = new ZamowienieStoiska("ZAM/2027/0001", DATA_ZLOZENIA, umowa,
                new BigDecimal("12.00"), pozycja, dostawca(3L));
        ReflectionTestUtils.setField(wlasne, "id", 10L);
        when(zamowienieStoiskaRepository.findByWykonawcaId(3L)).thenReturn(List.of(wlasne));

        aktualnyUzytkownik.ustaw(new KontekstUzytkownika(RolaUzytkownika.DOSTAWCA, 3L));

        List<ZamowienieStoiskaResponse> wynik = service.findAll();

        assertThat(wynik).hasSize(1);
        assertThat(wynik.getFirst().wykonawcaId()).isEqualTo(3L);
        verify(zamowienieStoiskaRepository).findByWykonawcaId(3L);
        verify(zamowienieStoiskaRepository, never()).findAll(any(Sort.class));
    }

    @Test
    void findAll_rolaKsiegowosc_zwracaWszystkieZamowienia() {
        Umowa umowa = umowa(1L);
        PozycjaCennika pozycja = pozycja(2L, TypStoiska.POWIERZCHNIA_POD_WLASNA_ZABUDOWE,
                new BigDecimal("400.00"));
        ZamowienieStoiska zamowienie = new ZamowienieStoiska("ZAM/2027/0001", DATA_ZLOZENIA, umowa,
                new BigDecimal("10.00"), pozycja, null);
        when(zamowienieStoiskaRepository.findAll(any(Sort.class))).thenReturn(List.of(zamowienie));

        aktualnyUzytkownik.ustaw(new KontekstUzytkownika(RolaUzytkownika.KSIEGOWOSC, null));

        assertThat(service.findAll()).hasSize(1);
        verify(zamowienieStoiskaRepository).findAll(any(Sort.class));
    }

    @Test
    void findById_rolaDostawcaWlasneZamowienie_zwracaZamowienie() {
        Umowa umowa = umowa(1L);
        PozycjaCennika pozycja = pozycja(2L, TypStoiska.STOISKO_ZABUDOWANE_PRZEZ_ORGANIZATORA,
                new BigDecimal("600.00"));
        ZamowienieStoiska wlasne = new ZamowienieStoiska("ZAM/2027/0001", DATA_ZLOZENIA, umowa,
                new BigDecimal("12.00"), pozycja, dostawca(3L));
        ReflectionTestUtils.setField(wlasne, "id", 10L);
        when(zamowienieStoiskaRepository.findById(10L)).thenReturn(Optional.of(wlasne));

        aktualnyUzytkownik.ustaw(new KontekstUzytkownika(RolaUzytkownika.DOSTAWCA, 3L));

        ZamowienieStoiskaResponse wynik = service.findById(10L);

        assertThat(wynik.id()).isEqualTo(10L);
        assertThat(wynik.wykonawcaId()).isEqualTo(3L);
    }

    @Test
    void findById_rolaDostawcaCudzeLubBezWykonawcy_rzucaForbiddenException() {
        Umowa umowa = umowa(1L);
        PozycjaCennika pozycja = pozycja(2L, TypStoiska.STOISKO_ZABUDOWANE_PRZEZ_ORGANIZATORA,
                new BigDecimal("600.00"));
        ZamowienieStoiska cudze = new ZamowienieStoiska("ZAM/2027/0001", DATA_ZLOZENIA, umowa,
                new BigDecimal("12.00"), pozycja, dostawca(4L));
        ZamowienieStoiska bezWykonawcy = new ZamowienieStoiska("ZAM/2027/0002", DATA_ZLOZENIA, umowa,
                new BigDecimal("10.00"), pozycja, null);
        when(zamowienieStoiskaRepository.findById(10L)).thenReturn(Optional.of(cudze));
        when(zamowienieStoiskaRepository.findById(11L)).thenReturn(Optional.of(bezWykonawcy));

        aktualnyUzytkownik.ustaw(new KontekstUzytkownika(RolaUzytkownika.DOSTAWCA, 3L));

        assertThatThrownBy(() -> service.findById(10L)).isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> service.findById(11L)).isInstanceOf(ForbiddenException.class);
    }

    @Test
    void zapis_rolaKsiegowoscIDostawca_rzucaForbiddenException() {
        ZamowienieStoiskaRequest request = new ZamowienieStoiskaRequest(
                DATA_ZLOZENIA, 1L, new BigDecimal("12.00"), 2L, 3L);

        for (KontekstUzytkownika kontekst : List.of(
                new KontekstUzytkownika(RolaUzytkownika.KSIEGOWOSC, null),
                new KontekstUzytkownika(RolaUzytkownika.DOSTAWCA, 3L))) {
            aktualnyUzytkownik.ustaw(kontekst);

            assertThatThrownBy(() -> service.create(request)).isInstanceOf(ForbiddenException.class);
            assertThatThrownBy(() -> service.createWithNumer("ZAM/2027/0099", request))
                    .isInstanceOf(ForbiddenException.class);
            assertThatThrownBy(() -> service.update(10L, request)).isInstanceOf(ForbiddenException.class);
            assertThatThrownBy(() -> service.delete(10L)).isInstanceOf(ForbiddenException.class);
        }

        verify(zamowienieStoiskaRepository, never()).save(any());
        verify(zamowienieStoiskaRepository, never()).delete(any());
        verify(naleznoscRepository, never()).save(any());
        verify(naleznoscRepository, never()).delete(any());
    }
}
