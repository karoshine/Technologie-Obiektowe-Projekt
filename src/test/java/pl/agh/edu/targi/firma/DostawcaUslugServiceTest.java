package pl.agh.edu.targi.firma;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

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
import pl.agh.edu.targi.zamowienie.ZamowienieStoiskaRepository;
import pl.agh.edu.targi.zamowienie.ZamowienieUslugiRepository;

@ExtendWith(MockitoExtension.class)
class DostawcaUslugServiceTest {

    private static final AdresDto ADRES = new AdresDto("ul. Budowlana 2", "31-200", "Kraków");

    @Mock
    private DostawcaUslugRepository dostawcaRepository;

    @Mock
    private FirmaRepository firmaRepository;

    @Mock
    private ZamowienieStoiskaRepository zamowienieStoiskaRepository;

    @Mock
    private ZamowienieUslugiRepository zamowienieUslugiRepository;

    private AktualnyUzytkownik aktualnyUzytkownik;
    private DostawcaUslugService service;

    @BeforeEach
    void setUp() {
        aktualnyUzytkownik = new AktualnyUzytkownik();
        service = new DostawcaUslugService(dostawcaRepository, firmaRepository, zamowienieStoiskaRepository,
                zamowienieUslugiRepository, new UprawnieniaService(aktualnyUzytkownik));
    }

    @AfterEach
    void tearDown() {
        aktualnyUzytkownik.wyczysc();
    }

    private static DostawcaUslug dostawca(Long id) {
        return dostawca(id, "Budex", "3333333333", RodzajUslugi.ZABUDOWA);
    }

    private static DostawcaUslug dostawca(Long id, String nazwa, String nip, RodzajUslugi rodzajUslugi) {
        DostawcaUslug dostawca = new DostawcaUslug(nazwa, nip, ADRES.toAdres(), "Anna Kowalska",
                "biuro@budex.pl", rodzajUslugi);
        ReflectionTestUtils.setField(dostawca, "id", id);
        return dostawca;
    }

    @Test
    void create_wolnyNip_ustawiaRodzajUslugi() {
        when(firmaRepository.existsByNip("3333333333")).thenReturn(false);
        when(dostawcaRepository.save(any(DostawcaUslug.class))).thenAnswer(wywolanie -> wywolanie.getArgument(0));
        DostawcaRequest request = new DostawcaRequest("Budex", "3333333333", ADRES, "Anna Kowalska",
                "biuro@budex.pl", RodzajUslugi.ZABUDOWA);

        DostawcaResponse wynik = service.create(request);

        assertThat(wynik.rodzajUslugi()).isEqualTo(RodzajUslugi.ZABUDOWA);
    }

    @Test
    void create_dostawcaUslugiDodatkowej_zapisujeNowyRodzajUslugi() {
        when(firmaRepository.existsByNip("4444444444")).thenReturn(false);
        when(dostawcaRepository.save(any(DostawcaUslug.class))).thenAnswer(wywolanie -> wywolanie.getArgument(0));
        DostawcaRequest request = new DostawcaRequest("ElektroMedia", "4444444444", ADRES, "Marek Kowal",
                "kontakt@elektromedia.pl", RodzajUslugi.MEDIA);

        DostawcaResponse wynik = service.create(request);

        assertThat(wynik.rodzajUslugi()).isEqualTo(RodzajUslugi.MEDIA);
    }

    @Test
    void findAll_bezFiltru_zwracaWszystkichDostawcow() {
        when(dostawcaRepository.findAll(any(Sort.class))).thenReturn(List.of(
                dostawca(1L, "Budex", "3333333333", RodzajUslugi.ZABUDOWA),
                dostawca(2L, "Hotel Targowy", "5555555555", RodzajUslugi.HOTEL)));

        List<DostawcaResponse> wynik = service.findAll(null);

        assertThat(wynik).extracting(DostawcaResponse::nazwa)
                .containsExactly("Budex", "Hotel Targowy");
    }

    @Test
    void findAll_zFiltremRodzajuUslugi_zwracaTylkoDostawcowDanegoRodzaju() {
        when(dostawcaRepository.findByRodzajUslugi(RodzajUslugi.PLASTYK)).thenReturn(List.of(
                dostawca(9L, "Studio Reklamy", "7777777777", RodzajUslugi.PLASTYK),
                dostawca(5L, "Baner Art", "6666666666", RodzajUslugi.PLASTYK)));

        List<DostawcaResponse> wynik = service.findAll(RodzajUslugi.PLASTYK);

        assertThat(wynik).extracting(DostawcaResponse::nazwa)
                .containsExactly("Baner Art", "Studio Reklamy");
        verify(dostawcaRepository, never()).findAll(any(Sort.class));
    }

    @Test
    void findAll_rolaDostawca_pozwalaNaOdczytSlownika() {
        aktualnyUzytkownik.ustaw(new KontekstUzytkownika(RolaUzytkownika.DOSTAWCA, 4L));
        when(dostawcaRepository.findByRodzajUslugi(RodzajUslugi.HOTEL)).thenReturn(List.of(
                dostawca(2L, "Hotel Targowy", "5555555555", RodzajUslugi.HOTEL)));

        List<DostawcaResponse> wynik = service.findAll(RodzajUslugi.HOTEL);

        assertThat(wynik).hasSize(1);
    }

    @Test
    void delete_dostawcaPrzypisanyDoZamowienia_rzucaBusinessRuleException() {
        when(dostawcaRepository.findById(4L)).thenReturn(Optional.of(dostawca(4L)));
        when(zamowienieStoiskaRepository.existsByWykonawcaId(4L)).thenReturn(true);

        assertThatThrownBy(() -> service.delete(4L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("zamówienia stoiska");
        verify(dostawcaRepository, never()).delete(any());
    }

    @Test
    void delete_dostawcaPrzypisanyDoZamowieniaUslugi_rzucaBusinessRuleException() {
        when(dostawcaRepository.findById(4L)).thenReturn(Optional.of(dostawca(4L)));
        when(zamowienieStoiskaRepository.existsByWykonawcaId(4L)).thenReturn(false);
        when(zamowienieUslugiRepository.existsByWykonawcaId(4L)).thenReturn(true);

        assertThatThrownBy(() -> service.delete(4L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("usługi dodatkowej");
        verify(dostawcaRepository, never()).delete(any());
    }

    @Test
    void delete_dostawcaBezZamowien_usuwaDostawce() {
        DostawcaUslug dostawca = dostawca(4L);
        when(dostawcaRepository.findById(4L)).thenReturn(Optional.of(dostawca));
        when(zamowienieStoiskaRepository.existsByWykonawcaId(4L)).thenReturn(false);
        when(zamowienieUslugiRepository.existsByWykonawcaId(4L)).thenReturn(false);

        service.delete(4L);

        verify(dostawcaRepository).delete(dostawca);
    }

    @Test
    void create_rolaDostawca_rzucaForbiddenException() {
        aktualnyUzytkownik.ustaw(new KontekstUzytkownika(RolaUzytkownika.DOSTAWCA, 4L));
        DostawcaRequest request = new DostawcaRequest("Budex", "3333333333", ADRES, "Anna Kowalska",
                "biuro@budex.pl", RodzajUslugi.ZABUDOWA);

        assertThatThrownBy(() -> service.create(request))
                .isInstanceOf(ForbiddenException.class);
        verify(dostawcaRepository, never()).save(any());
    }
}