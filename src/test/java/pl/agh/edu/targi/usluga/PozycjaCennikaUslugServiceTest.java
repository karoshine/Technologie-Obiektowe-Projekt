package pl.agh.edu.targi.usluga;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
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
import pl.agh.edu.targi.common.BusinessRuleException;
import pl.agh.edu.targi.common.ForbiddenException;
import pl.agh.edu.targi.common.NotFoundException;
import pl.agh.edu.targi.firma.RodzajUslugi;
import pl.agh.edu.targi.zamowienie.ZamowienieUslugiRepository;

@ExtendWith(MockitoExtension.class)
class PozycjaCennikaUslugServiceTest {

    @Mock
    private PozycjaCennikaUslugRepository repository;

    @Mock
    private ZamowienieUslugiRepository zamowienieUslugiRepository;

    private AktualnyUzytkownik aktualnyUzytkownik;
    private PozycjaCennikaUslugService service;

    @BeforeEach
    void setUp() {
        aktualnyUzytkownik = new AktualnyUzytkownik();
        service = new PozycjaCennikaUslugService(repository, zamowienieUslugiRepository,
                new UprawnieniaService(aktualnyUzytkownik));
    }

    @AfterEach
    void tearDown() {
        aktualnyUzytkownik.wyczysc();
    }

    private static PozycjaCennikaUslug pozycja(Long id, String kod, RodzajUslugi rodzajUslugi,
                                               JednostkaMiary jednostka, String cena, boolean wymagaZabudowy) {
        PozycjaCennikaUslug encja = new PozycjaCennikaUslug(kod, kod, rodzajUslugi, jednostka,
                new BigDecimal(cena), wymagaZabudowy, false, null);
        ReflectionTestUtils.setField(encja, "id", id);
        return encja;
    }

    private static PozycjaCennikaUslugRequest request(String kod, String cena) {
        return new PozycjaCennikaUslugRequest(kod, "Przyłącze prądu", RodzajUslugi.MEDIA, JednostkaMiary.SZT,
                new BigDecimal(cena), false, false, null);
    }

    @Test
    void create_wolnyKod_zapisujeCeneZeSkala2() {
        PozycjaCennikaUslugRequest request = request("PRAD", "250.555");
        when(repository.findByKod("PRAD")).thenReturn(Optional.empty());
        when(repository.save(any(PozycjaCennikaUslug.class))).thenAnswer(wywolanie -> {
            PozycjaCennikaUslug zapisana = wywolanie.getArgument(0);
            ReflectionTestUtils.setField(zapisana, "id", 1L);
            return zapisana;
        });

        PozycjaCennikaUslugResponse wynik = service.create(request);

        assertThat(wynik.id()).isEqualTo(1L);
        assertThat(wynik.cenaJednostkowa()).isEqualByComparingTo("250.56");
        assertThat(wynik.cenaJednostkowa().scale()).isEqualTo(2);
    }

    @Test
    void create_zajetyKod_rzucaBusinessRuleException() {
        when(repository.findByKod("PRAD")).thenReturn(
                Optional.of(pozycja(1L, "PRAD", RodzajUslugi.MEDIA, JednostkaMiary.SZT, "250.00", false)));

        assertThatThrownBy(() -> service.create(request("PRAD", "300.00")))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("PRAD");
        verify(repository, never()).save(any());
    }

    @Test
    void create_rolaKsiegowosc_rzucaForbiddenException() {
        aktualnyUzytkownik.ustaw(new KontekstUzytkownika(RolaUzytkownika.KSIEGOWOSC, null));

        assertThatThrownBy(() -> service.create(request("PRAD", "250.00")))
                .isInstanceOf(ForbiddenException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void update_zajetyKodInnejPozycji_rzucaBusinessRuleException() {
        when(repository.findById(1L)).thenReturn(
                Optional.of(pozycja(1L, "WODA", RodzajUslugi.MEDIA, JednostkaMiary.SZT, "180.00", false)));
        when(repository.findByKod("PRAD")).thenReturn(
                Optional.of(pozycja(2L, "PRAD", RodzajUslugi.MEDIA, JednostkaMiary.SZT, "250.00", false)));

        assertThatThrownBy(() -> service.update(1L, request("PRAD", "300.00")))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("PRAD");
    }

    @Test
    void update_tenSamKod_aktualizujePolaIZaokraglaCene() {
        PozycjaCennikaUslug pozycja = pozycja(1L, "PRAD", RodzajUslugi.MEDIA, JednostkaMiary.SZT, "250.00", false);
        when(repository.findById(1L)).thenReturn(Optional.of(pozycja));
        when(repository.findByKod("PRAD")).thenReturn(Optional.of(pozycja));

        PozycjaCennikaUslugResponse wynik = service.update(1L, new PozycjaCennikaUslugRequest("PRAD",
                "Przyłącze prądu 230V", RodzajUslugi.MEDIA, JednostkaMiary.SZT, new BigDecimal("319.994"),
                false, false, null));

        assertThat(wynik.nazwa()).isEqualTo("Przyłącze prądu 230V");
        assertThat(wynik.cenaJednostkowa()).isEqualByComparingTo("319.99");
        assertThat(pozycja.getCenaJednostkowa()).isEqualByComparingTo("319.99");
    }

    @Test
    void update_rolaDostawca_rzucaForbiddenException() {
        aktualnyUzytkownik.ustaw(new KontekstUzytkownika(RolaUzytkownika.DOSTAWCA, 3L));

        assertThatThrownBy(() -> service.update(1L, request("PRAD", "250.00")))
                .isInstanceOf(ForbiddenException.class);
        verify(repository, never()).findById(any());
    }

    @Test
    void findById_nieistniejaceId_rzucaNotFoundException() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(99L))
                .isInstanceOf(NotFoundException.class);
    }

    @Test
    void findAll_bezFiltrow_zwracaPozycjePosortowanePoId() {
        when(repository.findAll(any(Sort.class))).thenReturn(List.of(
                pozycja(1L, "PRAD", RodzajUslugi.MEDIA, JednostkaMiary.SZT, "250.00", false),
                pozycja(2L, "KRZESELKO", RodzajUslugi.ZABUDOWA, JednostkaMiary.SZT, "40.00", true)));

        List<PozycjaCennikaUslugResponse> wynik = service.findAll(null, null);

        assertThat(wynik).extracting(PozycjaCennikaUslugResponse::kod)
                .containsExactly("PRAD", "KRZESELKO");
    }

    @Test
    void findAll_filtrRodzajuIZabudowy_zwracaTylkoPasujacePozycje() {
        when(repository.findByRodzajUslugi(RodzajUslugi.PLASTYK)).thenReturn(List.of(
                pozycja(3L, "BANER", RodzajUslugi.PLASTYK, JednostkaMiary.M, "90.00", false),
                pozycja(4L, "FRYZ", RodzajUslugi.PLASTYK, JednostkaMiary.M2, "120.00", true)));

        List<PozycjaCennikaUslugResponse> wynik = service.findAll(RodzajUslugi.PLASTYK, true);

        assertThat(wynik).extracting(PozycjaCennikaUslugResponse::kod).containsExactly("FRYZ");
    }

    @Test
    void findAll_filtrSamejZabudowy_korzystaZZapytaniaRepozytorium() {
        when(repository.findByWymagaZabudowyOrganizatora(true)).thenReturn(List.of(
                pozycja(4L, "FRYZ", RodzajUslugi.PLASTYK, JednostkaMiary.M2, "120.00", true),
                pozycja(2L, "KRZESELKO", RodzajUslugi.ZABUDOWA, JednostkaMiary.SZT, "40.00", true)));

        List<PozycjaCennikaUslugResponse> wynik = service.findAll(null, true);

        assertThat(wynik).extracting(PozycjaCennikaUslugResponse::kod)
                .containsExactly("KRZESELKO", "FRYZ");
        verify(repository, never()).findAll(any(Sort.class));
    }

    @Test
    void delete_pozycjaUzytaWZamowieniuUslugi_rzucaBusinessRuleException() {
        when(repository.findById(1L)).thenReturn(
                Optional.of(pozycja(1L, "PRAD", RodzajUslugi.MEDIA, JednostkaMiary.SZT, "250.00", false)));
        when(zamowienieUslugiRepository.existsByPozycjaCennikaUslugId(1L)).thenReturn(true);

        assertThatThrownBy(() -> service.delete(1L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("usługi dodatkowej");
        verify(repository, never()).delete(any());
    }

    @Test
    void delete_pozycjaBezZamowien_usuwaPozycje() {
        PozycjaCennikaUslug pozycja = pozycja(1L, "PRAD", RodzajUslugi.MEDIA, JednostkaMiary.SZT, "250.00", false);
        when(repository.findById(1L)).thenReturn(Optional.of(pozycja));
        when(zamowienieUslugiRepository.existsByPozycjaCennikaUslugId(1L)).thenReturn(false);

        service.delete(1L);

        verify(repository).delete(pozycja);
    }
}