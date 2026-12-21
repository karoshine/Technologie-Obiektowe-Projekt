package pl.agh.edu.targi.firma;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import pl.agh.edu.targi.auth.AktualnyUzytkownik;
import pl.agh.edu.targi.auth.KontekstUzytkownika;
import pl.agh.edu.targi.auth.RolaUzytkownika;
import pl.agh.edu.targi.auth.UprawnieniaService;
import pl.agh.edu.targi.common.BusinessRuleException;
import pl.agh.edu.targi.common.ForbiddenException;
import pl.agh.edu.targi.zamowienie.ZamowienieStoiskaRepository;

@ExtendWith(MockitoExtension.class)
class DostawcaUslugServiceTest {

    private static final AdresDto ADRES = new AdresDto("ul. Budowlana 2", "31-200", "Kraków");

    @Mock
    private DostawcaUslugRepository dostawcaRepository;

    @Mock
    private FirmaRepository firmaRepository;

    @Mock
    private ZamowienieStoiskaRepository zamowienieStoiskaRepository;

    private AktualnyUzytkownik aktualnyUzytkownik;
    private DostawcaUslugService service;

    @BeforeEach
    void setUp() {
        aktualnyUzytkownik = new AktualnyUzytkownik();
        service = new DostawcaUslugService(dostawcaRepository, firmaRepository, zamowienieStoiskaRepository,
                new UprawnieniaService(aktualnyUzytkownik));
    }

    @AfterEach
    void tearDown() {
        aktualnyUzytkownik.wyczysc();
    }

    private static DostawcaUslug dostawca(Long id) {
        DostawcaUslug dostawca = new DostawcaUslug("Budex", "3333333333", ADRES.toAdres(), "Anna Kowalska",
                "biuro@budex.pl", RodzajUslugi.ZABUDOWA);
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
    void delete_dostawcaPrzypisanyDoZamowienia_rzucaBusinessRuleException() {
        when(dostawcaRepository.findById(4L)).thenReturn(Optional.of(dostawca(4L)));
        when(zamowienieStoiskaRepository.existsByWykonawcaId(4L)).thenReturn(true);

        assertThatThrownBy(() -> service.delete(4L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("wykonawcą");
        verify(dostawcaRepository, never()).delete(any());
    }

    @Test
    void delete_dostawcaBezZamowien_usuwaDostawce() {
        DostawcaUslug dostawca = dostawca(4L);
        when(dostawcaRepository.findById(4L)).thenReturn(Optional.of(dostawca));
        when(zamowienieStoiskaRepository.existsByWykonawcaId(4L)).thenReturn(false);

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
