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
import pl.agh.edu.targi.usluga.JednostkaMiary;
import pl.agh.edu.targi.usluga.PozycjaCennikaUslug;
import pl.agh.edu.targi.usluga.PozycjaCennikaUslugRepository;

@ExtendWith(MockitoExtension.class)
class ZamowienieUslugiServiceTest {

    private static final LocalDate DATA_ZLOZENIA = LocalDate.of(2027, 4, 1);

    @Mock
    private ZamowienieUslugiRepository zamowienieUslugiRepository;

    @Mock
    private ZamowienieStoiskaRepository zamowienieStoiskaRepository;

    @Mock
    private ZamowienieRepository zamowienieRepository;

    @Mock
    private UmowaRepository umowaRepository;

    @Mock
    private PozycjaCennikaUslugRepository pozycjaCennikaUslugRepository;

    @Mock
    private DostawcaUslugRepository dostawcaUslugRepository;

    @Mock
    private NaleznoscRepository naleznoscRepository;

    @Mock
    private NumerZamowieniaGenerator numerGenerator;

    private AktualnyUzytkownik aktualnyUzytkownik;
    private ZamowienieUslugiService service;

    @BeforeEach
    void setUp() {
        aktualnyUzytkownik = new AktualnyUzytkownik();
        service = new ZamowienieUslugiService(
                zamowienieUslugiRepository,
                zamowienieStoiskaRepository,
                zamowienieRepository,
                umowaRepository,
                pozycjaCennikaUslugRepository,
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

    private static PozycjaCennikaUslug pozycja(Long id, String kod, RodzajUslugi rodzaj, JednostkaMiary jednostka,
            String cena, boolean wymagaZabudowy, boolean wymagaSzczegolow, String opis) {
        PozycjaCennikaUslug pozycja = new PozycjaCennikaUslug(kod, "Usługa " + kod, rodzaj, jednostka,
                new BigDecimal(cena), wymagaZabudowy, wymagaSzczegolow, opis);
        ReflectionTestUtils.setField(pozycja, "id", id);
        return pozycja;
    }

    private static PozycjaCennikaUslug prad() {
        return pozycja(2L, "PRAD", RodzajUslugi.MEDIA, JednostkaMiary.SZT, "120.00", false, false, null);
    }

    private static DostawcaUslug dostawca(Long id, RodzajUslugi rodzaj) {
        Adres adres = new Adres("ul. Krótka 2", "30-002", "Kraków");
        DostawcaUslug dostawca = new DostawcaUslug("Dostawca " + id, "555555555" + id, adres, "Piotr Kot",
                "biuro" + id + "@dostawca.pl", rodzaj);
        ReflectionTestUtils.setField(dostawca, "id", id);
        return dostawca;
    }

    private static ZamowienieUslugiRequest request(Long pozycjaId, String ilosc, Long wykonawcaId,
            String szczegoly) {
        return new ZamowienieUslugiRequest(DATA_ZLOZENIA, 1L, pozycjaId, new BigDecimal(ilosc), wykonawcaId,
                szczegoly);
    }

    private static ZamowienieUslugi istniejaceZamowienie(Long id, DostawcaUslug wykonawca) {
        ZamowienieUslugi zamowienie = new ZamowienieUslugi("ZAM/2027/0007", DATA_ZLOZENIA, umowa(1L), prad(),
                new BigDecimal("3.00"), wykonawca, null);
        ReflectionTestUtils.setField(zamowienie, "id", id);
        return zamowienie;
    }

    private void przygotujPoprawneZapisy(PozycjaCennikaUslug pozycja, DostawcaUslug wykonawca) {
        when(umowaRepository.findById(1L)).thenReturn(Optional.of(umowa(1L)));
        when(pozycjaCennikaUslugRepository.findById(pozycja.getId())).thenReturn(Optional.of(pozycja));
        when(dostawcaUslugRepository.findById(wykonawca.getId())).thenReturn(Optional.of(wykonawca));
        when(zamowienieStoiskaRepository.existsByUmowaId(1L)).thenReturn(true);
        when(zamowienieUslugiRepository.save(any(ZamowienieUslugi.class))).thenAnswer(wywolanie -> {
            ZamowienieUslugi z = wywolanie.getArgument(0);
            ReflectionTestUtils.setField(z, "id", 10L);
            return z;
        });
    }

    @Test
    void create_umowaBezStoiska_rzucaBusinessRuleException() {
        when(umowaRepository.findById(1L)).thenReturn(Optional.of(umowa(1L)));
        when(pozycjaCennikaUslugRepository.findById(2L)).thenReturn(Optional.of(prad()));
        when(dostawcaUslugRepository.findById(4L)).thenReturn(Optional.of(dostawca(4L, RodzajUslugi.MEDIA)));
        when(zamowienieStoiskaRepository.existsByUmowaId(1L)).thenReturn(false);

        assertThatThrownBy(() -> service.create(request(2L, "3", 4L, null)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("zamówienie stoiska");
        verify(zamowienieUslugiRepository, never()).save(any());
        verify(naleznoscRepository, never()).save(any());
    }

    @Test
    void create_sprzetBezStoiskaZabudowanegoPrzezOrganizatora_rzucaBusinessRuleException() {
        PozycjaCennikaUslug krzeselko = pozycja(5L, "KRZESELKO", RodzajUslugi.ZABUDOWA, JednostkaMiary.SZT,
                "50.00", true, false, null);
        when(umowaRepository.findById(1L)).thenReturn(Optional.of(umowa(1L)));
        when(pozycjaCennikaUslugRepository.findById(5L)).thenReturn(Optional.of(krzeselko));
        when(dostawcaUslugRepository.findById(3L)).thenReturn(Optional.of(dostawca(3L, RodzajUslugi.ZABUDOWA)));
        when(zamowienieStoiskaRepository.existsByUmowaId(1L)).thenReturn(true);
        when(zamowienieStoiskaRepository.existsByUmowaIdAndPozycjaCennikaTypStoiska(1L,
                TypStoiska.STOISKO_ZABUDOWANE_PRZEZ_ORGANIZATORA)).thenReturn(false);

        assertThatThrownBy(() -> service.create(request(5L, "4", 3L, null)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("zabudowanego przez organizatora");
        verify(zamowienieUslugiRepository, never()).save(any());
    }

    @Test
    void create_sprzetPrzyStoiskuZabudowanymPrzezOrganizatora_tworzyZamowienie() {
        PozycjaCennikaUslug krzeselko = pozycja(5L, "KRZESELKO", RodzajUslugi.ZABUDOWA, JednostkaMiary.SZT,
                "50.00", true, false, null);
        DostawcaUslug wykonawca = dostawca(3L, RodzajUslugi.ZABUDOWA);
        przygotujPoprawneZapisy(krzeselko, wykonawca);
        when(zamowienieStoiskaRepository.existsByUmowaIdAndPozycjaCennikaTypStoiska(1L,
                TypStoiska.STOISKO_ZABUDOWANE_PRZEZ_ORGANIZATORA)).thenReturn(true);
        when(numerGenerator.nastepnyNumer(DATA_ZLOZENIA)).thenReturn("ZAM/2027/0010");

        ZamowienieUslugiResponse wynik = service.create(request(5L, "5.00", 3L, null));

        assertThat(wynik.kwota()).isEqualByComparingTo("250.00");
        assertThat(wynik.kodUslugi()).isEqualTo("KRZESELKO");
        assertThat(wynik.wymagaZabudowyOrganizatora()).isTrue();
    }

    @Test
    void create_wykonawcaInnegoRodzajuNizUsluga_rzucaBusinessRuleException() {
        when(umowaRepository.findById(1L)).thenReturn(Optional.of(umowa(1L)));
        when(pozycjaCennikaUslugRepository.findById(2L)).thenReturn(Optional.of(prad()));
        when(dostawcaUslugRepository.findById(4L)).thenReturn(Optional.of(dostawca(4L, RodzajUslugi.HOTEL)));
        when(zamowienieStoiskaRepository.existsByUmowaId(1L)).thenReturn(true);

        assertThatThrownBy(() -> service.create(request(2L, "3", 4L, null)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("MEDIA");
        verify(zamowienieUslugiRepository, never()).save(any());
    }

    @Test
    void create_niecalkowitaIloscDlaSztuk_rzucaBusinessRuleException() {
        when(umowaRepository.findById(1L)).thenReturn(Optional.of(umowa(1L)));
        when(pozycjaCennikaUslugRepository.findById(2L)).thenReturn(Optional.of(prad()));
        when(dostawcaUslugRepository.findById(4L)).thenReturn(Optional.of(dostawca(4L, RodzajUslugi.MEDIA)));
        when(zamowienieStoiskaRepository.existsByUmowaId(1L)).thenReturn(true);

        assertThatThrownBy(() -> service.create(request(2L, "2.5", 4L, null)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("liczbą całkowitą");
        verify(zamowienieUslugiRepository, never()).save(any());
    }

    @Test
    void create_ulamkowaIloscDlaMetrow_tworzyZamowienie() {
        PozycjaCennikaUslug baner = pozycja(6L, "BANER", RodzajUslugi.PLASTYK, JednostkaMiary.M, "100.00", false,
                false, null);
        DostawcaUslug wykonawca = dostawca(7L, RodzajUslugi.PLASTYK);
        przygotujPoprawneZapisy(baner, wykonawca);
        when(numerGenerator.nastepnyNumer(DATA_ZLOZENIA)).thenReturn("ZAM/2027/0010");

        ZamowienieUslugiResponse wynik = service.create(request(6L, "2.5", 7L, null));

        assertThat(wynik.ilosc()).isEqualByComparingTo("2.50");
        assertThat(wynik.kwota()).isEqualByComparingTo("250.00");
    }

    @Test
    void create_parkingBezSzczegolow_rzucaBusinessRuleExceptionZPodpowiedzia() {
        PozycjaCennikaUslug parking = pozycja(8L, "PARKING", RodzajUslugi.PARKING, JednostkaMiary.SZT, "80.00",
                false, true, "Numery rejestracyjne pojazdów");
        when(umowaRepository.findById(1L)).thenReturn(Optional.of(umowa(1L)));
        when(pozycjaCennikaUslugRepository.findById(8L)).thenReturn(Optional.of(parking));
        when(dostawcaUslugRepository.findById(9L)).thenReturn(Optional.of(dostawca(9L, RodzajUslugi.PARKING)));
        when(zamowienieStoiskaRepository.existsByUmowaId(1L)).thenReturn(true);

        assertThatThrownBy(() -> service.create(request(8L, "2", 9L, "   ")))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Numery rejestracyjne pojazdów");
        verify(zamowienieUslugiRepository, never()).save(any());
    }

    @Test
    void create_parkingZeSzczegolami_zapisujeSzczegoly() {
        PozycjaCennikaUslug parking = pozycja(8L, "PARKING", RodzajUslugi.PARKING, JednostkaMiary.SZT, "80.00",
                false, true, "Numery rejestracyjne pojazdów");
        DostawcaUslug wykonawca = dostawca(9L, RodzajUslugi.PARKING);
        przygotujPoprawneZapisy(parking, wykonawca);
        when(numerGenerator.nastepnyNumer(DATA_ZLOZENIA)).thenReturn("ZAM/2027/0010");

        ZamowienieUslugiResponse wynik = service.create(request(8L, "2", 9L, "KR 12345, KR 54321"));

        assertThat(wynik.szczegoly()).isEqualTo("KR 12345, KR 54321");
        assertThat(wynik.kwota()).isEqualByComparingTo("160.00");
    }

    @Test
    void create_poprawneZamowienie_tworzyNaleznoscZPoprawnaKwotaITerminem() {
        przygotujPoprawneZapisy(prad(), dostawca(4L, RodzajUslugi.MEDIA));
        when(numerGenerator.nastepnyNumer(DATA_ZLOZENIA)).thenReturn("ZAM/2027/0010");

        ZamowienieUslugiResponse wynik = service.create(request(2L, "3", 4L, null));

        assertThat(wynik.id()).isEqualTo(10L);
        assertThat(wynik.numer()).isEqualTo("ZAM/2027/0010");
        assertThat(wynik.kwota()).isEqualByComparingTo("360.00");
        assertThat(wynik.wykonawcaId()).isEqualTo(4L);

        ArgumentCaptor<Naleznosc> captor = ArgumentCaptor.forClass(Naleznosc.class);
        verify(naleznoscRepository).save(captor.capture());
        Naleznosc naleznosc = captor.getValue();
        assertThat(naleznosc.getKwota()).isEqualByComparingTo("360.00");
        assertThat(naleznosc.getTerminPlatnosci()).isEqualTo(DATA_ZLOZENIA.plusDays(14));
        assertThat(naleznosc.getStatus()).isEqualTo(StatusNaleznosci.NIEOPLACONA);
    }

    @Test
    void create_rolaKsiegowosc_rzucaForbiddenException() {
        aktualnyUzytkownik.ustaw(new KontekstUzytkownika(RolaUzytkownika.KSIEGOWOSC, null));

        assertThatThrownBy(() -> service.create(request(2L, "3", 4L, null)))
                .isInstanceOf(ForbiddenException.class);
        verify(zamowienieUslugiRepository, never()).save(any());
    }

    @Test
    void create_nieistniejacaUmowa_rzucaNotFoundException() {
        when(umowaRepository.findById(1L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(request(2L, "3", 4L, null)))
                .isInstanceOf(NotFoundException.class);
        verify(zamowienieUslugiRepository, never()).save(any());
    }

    @Test
    void createWithNumer_numerJuzIstnieje_rzucaBusinessRuleException() {
        when(zamowienieRepository.findByNumer("ZAM/2027/0007"))
                .thenReturn(Optional.of(istniejaceZamowienie(10L, dostawca(4L, RodzajUslugi.MEDIA))));

        assertThatThrownBy(() -> service.createWithNumer("ZAM/2027/0007", request(2L, "3", 4L, null)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("ZAM/2027/0007");
        verify(zamowienieUslugiRepository, never()).save(any());
    }

    @Test
    void createWithNumer_poprawneDane_zachowujeNumerZPliku() {
        przygotujPoprawneZapisy(prad(), dostawca(4L, RodzajUslugi.MEDIA));
        when(zamowienieRepository.findByNumer("ZAM/2027/0042")).thenReturn(Optional.empty());

        ZamowienieUslugiResponse wynik = service.createWithNumer("ZAM/2027/0042", request(2L, "3", 4L, null));

        assertThat(wynik.numer()).isEqualTo("ZAM/2027/0042");
        verify(numerGenerator, never()).nastepnyNumer(any());
        verify(naleznoscRepository).save(any(Naleznosc.class));
    }

    @Test
    void update_naleznoscOplacona_rzucaBusinessRuleException() {
        ZamowienieUslugi istniejace = istniejaceZamowienie(10L, dostawca(4L, RodzajUslugi.MEDIA));
        Naleznosc oplacona = new Naleznosc(istniejace, new BigDecimal("360.00"), DATA_ZLOZENIA.plusDays(14),
                StatusNaleznosci.OPLACONA);
        when(zamowienieUslugiRepository.findById(10L)).thenReturn(Optional.of(istniejace));
        when(naleznoscRepository.findByZamowienieId(10L)).thenReturn(Optional.of(oplacona));

        assertThatThrownBy(() -> service.update(10L, request(2L, "5", 4L, null)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("opłaconą należnością");
    }

    @Test
    void update_naleznoscNieoplacona_przeliczaKwoteNaleznosci() {
        DostawcaUslug wykonawca = dostawca(4L, RodzajUslugi.MEDIA);
        ZamowienieUslugi istniejace = istniejaceZamowienie(10L, wykonawca);
        Naleznosc nieoplacona = new Naleznosc(istniejace, new BigDecimal("360.00"), DATA_ZLOZENIA.plusDays(14),
                StatusNaleznosci.NIEOPLACONA);
        when(zamowienieUslugiRepository.findById(10L)).thenReturn(Optional.of(istniejace));
        when(naleznoscRepository.findByZamowienieId(10L)).thenReturn(Optional.of(nieoplacona));
        when(umowaRepository.findById(1L)).thenReturn(Optional.of(umowa(1L)));
        when(pozycjaCennikaUslugRepository.findById(2L)).thenReturn(Optional.of(prad()));
        when(dostawcaUslugRepository.findById(4L)).thenReturn(Optional.of(wykonawca));
        when(zamowienieStoiskaRepository.existsByUmowaId(1L)).thenReturn(true);

        ZamowienieUslugiResponse wynik = service.update(10L, request(2L, "5", 4L, null));

        assertThat(wynik.kwota()).isEqualByComparingTo("600.00");
        assertThat(nieoplacona.getKwota()).isEqualByComparingTo("600.00");
    }

    @Test
    void delete_naleznoscNieoplacona_usuwaNaleznoscIZamowienie() {
        ZamowienieUslugi istniejace = istniejaceZamowienie(10L, dostawca(4L, RodzajUslugi.MEDIA));
        Naleznosc nieoplacona = new Naleznosc(istniejace, new BigDecimal("360.00"), DATA_ZLOZENIA.plusDays(14),
                StatusNaleznosci.NIEOPLACONA);
        when(zamowienieUslugiRepository.findById(10L)).thenReturn(Optional.of(istniejace));
        when(naleznoscRepository.findByZamowienieId(10L)).thenReturn(Optional.of(nieoplacona));

        service.delete(10L);

        verify(naleznoscRepository).delete(nieoplacona);
        verify(zamowienieUslugiRepository).delete(istniejace);
    }

    @Test
    void delete_naleznoscOplacona_rzucaBusinessRuleException() {
        ZamowienieUslugi istniejace = istniejaceZamowienie(10L, dostawca(4L, RodzajUslugi.MEDIA));
        Naleznosc oplacona = new Naleznosc(istniejace, new BigDecimal("360.00"), DATA_ZLOZENIA.plusDays(14),
                StatusNaleznosci.OPLACONA);
        when(zamowienieUslugiRepository.findById(10L)).thenReturn(Optional.of(istniejace));
        when(naleznoscRepository.findByZamowienieId(10L)).thenReturn(Optional.of(oplacona));

        assertThatThrownBy(() -> service.delete(10L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("opłaconą należnością");
        verify(naleznoscRepository, never()).delete(any());
        verify(zamowienieUslugiRepository, never()).delete(any());
    }

    @Test
    void findById_nieistniejaceId_rzucaNotFoundException() {
        when(zamowienieUslugiRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(99L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Nie znaleziono: Zamówienie usługi o id 99");
    }

    @Test
    void findById_dostawcaCudzegoZamowienia_rzucaForbiddenException() {
        when(zamowienieUslugiRepository.findById(10L))
                .thenReturn(Optional.of(istniejaceZamowienie(10L, dostawca(4L, RodzajUslugi.MEDIA))));
        aktualnyUzytkownik.ustaw(new KontekstUzytkownika(RolaUzytkownika.DOSTAWCA, 5L));

        assertThatThrownBy(() -> service.findById(10L)).isInstanceOf(ForbiddenException.class);
    }

    @Test
    void findById_dostawcaWlasnegoZamowienia_zwracaZamowienie() {
        when(zamowienieUslugiRepository.findById(10L))
                .thenReturn(Optional.of(istniejaceZamowienie(10L, dostawca(4L, RodzajUslugi.MEDIA))));
        aktualnyUzytkownik.ustaw(new KontekstUzytkownika(RolaUzytkownika.DOSTAWCA, 4L));

        ZamowienieUslugiResponse wynik = service.findById(10L);

        assertThat(wynik.id()).isEqualTo(10L);
        assertThat(wynik.wykonawcaId()).isEqualTo(4L);
    }

    @Test
    void findAll_rolaDostawca_zwracaTylkoWlasneZamowienia() {
        ZamowienieUslugi wlasne = istniejaceZamowienie(10L, dostawca(4L, RodzajUslugi.MEDIA));
        when(zamowienieUslugiRepository.findByWykonawcaId(4L)).thenReturn(List.of(wlasne));
        aktualnyUzytkownik.ustaw(new KontekstUzytkownika(RolaUzytkownika.DOSTAWCA, 4L));

        List<ZamowienieUslugiResponse> wynik = service.findAll(null);

        assertThat(wynik).hasSize(1);
        assertThat(wynik.getFirst().wykonawcaId()).isEqualTo(4L);
        verify(zamowienieUslugiRepository).findByWykonawcaId(4L);
        verify(zamowienieUslugiRepository, never()).findAll(any(Sort.class));
    }

    @Test
    void findAll_rolaBiuroZUmowaId_filtrujePoUmowie() {
        ZamowienieUslugi zamowienie = istniejaceZamowienie(10L, dostawca(4L, RodzajUslugi.MEDIA));
        when(zamowienieUslugiRepository.findByUmowaId(1L)).thenReturn(List.of(zamowienie));

        List<ZamowienieUslugiResponse> wynik = service.findAll(1L);

        assertThat(wynik).hasSize(1);
        verify(zamowienieUslugiRepository).findByUmowaId(1L);
    }

    @Test
    void findAll_rolaKsiegowoscBezFiltra_zwracaWszystkieZamowienia() {
        ZamowienieUslugi zamowienie = istniejaceZamowienie(10L, dostawca(4L, RodzajUslugi.MEDIA));
        when(zamowienieUslugiRepository.findAll(any(Sort.class))).thenReturn(List.of(zamowienie));
        aktualnyUzytkownik.ustaw(new KontekstUzytkownika(RolaUzytkownika.KSIEGOWOSC, null));

        List<ZamowienieUslugiResponse> wynik = service.findAll(null);

        assertThat(wynik).hasSize(1);
        verify(zamowienieUslugiRepository, never()).findByWykonawcaId(any());
    }
}
