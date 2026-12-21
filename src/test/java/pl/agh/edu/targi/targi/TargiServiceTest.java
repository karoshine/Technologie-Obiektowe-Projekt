package pl.agh.edu.targi.targi;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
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
import pl.agh.edu.targi.common.NotFoundException;
import pl.agh.edu.targi.firma.Adres;
import pl.agh.edu.targi.firma.BiuroTargow;
import pl.agh.edu.targi.firma.BiuroTargowRepository;

@ExtendWith(MockitoExtension.class)
class TargiServiceTest {

    @Mock
    private TargiRepository targiRepository;

    @Mock
    private BiuroTargowRepository biuroRepository;

    private AktualnyUzytkownik aktualnyUzytkownik;
    private TargiService service;

    @BeforeEach
    void setUp() {
        aktualnyUzytkownik = new AktualnyUzytkownik();
        service = new TargiService(targiRepository, biuroRepository,
                new UprawnieniaService(aktualnyUzytkownik));
    }

    @AfterEach
    void tearDown() {
        aktualnyUzytkownik.wyczysc();
    }

    private static BiuroTargow biuro(Long id) {
        Adres adres = new Adres("ul. Reymonta 19", "30-059", "Kraków");
        BiuroTargow biuro = new BiuroTargow("Biuro Targów", "9876543210", adres, "Anna Kowalska", "biuro@targi.pl");
        ReflectionTestUtils.setField(biuro, "id", id);
        return biuro;
    }

    @Test
    void create_dataOdPoDataDo_rzucaWyjatek() {
        TargiRequest request = new TargiRequest(
                "Targi Pracy 2027",
                LocalDate.of(2027, 5, 15),
                LocalDate.of(2027, 5, 10),
                1L);

        assertThatThrownBy(() -> service.create(request))
                .isInstanceOf(IllegalArgumentException.class);
        verify(targiRepository, never()).save(any());
    }

    @Test
    void create_poprawneDane_zapisujeIZwracaTargi() {
        BiuroTargow biuro = biuro(1L);
        TargiRequest request = new TargiRequest(
                "Wiosenne Targi Pracy 2027",
                LocalDate.of(2027, 4, 15),
                LocalDate.of(2027, 4, 17),
                1L);
        when(targiRepository.findByNazwa("Wiosenne Targi Pracy 2027")).thenReturn(Optional.empty());
        when(biuroRepository.findById(1L)).thenReturn(Optional.of(biuro));
        when(targiRepository.save(any(Targi.class))).thenAnswer(wywolanie -> {
            Targi t = wywolanie.getArgument(0);
            ReflectionTestUtils.setField(t, "id", 10L);
            return t;
        });

        TargiResponse wynik = service.create(request);

        assertThat(wynik.id()).isEqualTo(10L);
        assertThat(wynik.nazwa()).isEqualTo("Wiosenne Targi Pracy 2027");
        assertThat(wynik.biuroId()).isEqualTo(1L);
        assertThat(wynik.nazwaBiura()).isEqualTo("Biuro Targów");
    }

    @Test
    void create_nieistniejaceBiuro_rzucaNotFoundException() {
        TargiRequest request = new TargiRequest(
                "Targi Pracy 2027",
                LocalDate.of(2027, 4, 15),
                LocalDate.of(2027, 4, 17),
                99L);
        when(targiRepository.findByNazwa("Targi Pracy 2027")).thenReturn(Optional.empty());
        when(biuroRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(request))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Nie znaleziono: Biuro targów o id 99");
        verify(targiRepository, never()).save(any());
    }

    @Test
    void create_duplikatNazwy_rzucaBusinessRuleException() {
        TargiRequest request = new TargiRequest(
                "Targi Pracy 2027",
                LocalDate.of(2027, 4, 15),
                LocalDate.of(2027, 4, 17),
                1L);
        Targi istniejace = new Targi("Targi Pracy 2027", LocalDate.of(2027, 4, 15),
                LocalDate.of(2027, 4, 17), biuro(1L));
        when(targiRepository.findByNazwa("Targi Pracy 2027")).thenReturn(Optional.of(istniejace));

        assertThatThrownBy(() -> service.create(request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("Targi Pracy 2027");
        verify(targiRepository, never()).save(any());
    }

    @Test
    void findById_nieistniejaceId_rzucaNotFoundException() {
        when(targiRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(99L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Nie znaleziono: Targi o id 99");
    }

    @Test
    void zapis_rolaKsiegowosc_rzucaForbiddenException() {
        aktualnyUzytkownik.ustaw(new KontekstUzytkownika(RolaUzytkownika.KSIEGOWOSC, null));
        TargiRequest request = new TargiRequest(
                "Targi Pracy 2027",
                LocalDate.of(2027, 4, 15),
                LocalDate.of(2027, 4, 17),
                1L);

        assertThatThrownBy(() -> service.create(request))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> service.update(1L, request))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> service.delete(1L))
                .isInstanceOf(ForbiddenException.class);
        verify(targiRepository, never()).save(any());
        verify(targiRepository, never()).delete(any());
    }

    @Test
    void zapis_rolaDostawca_rzucaForbiddenException() {
        aktualnyUzytkownik.ustaw(new KontekstUzytkownika(RolaUzytkownika.DOSTAWCA, 4L));
        TargiRequest request = new TargiRequest(
                "Targi Pracy 2027",
                LocalDate.of(2027, 4, 15),
                LocalDate.of(2027, 4, 17),
                1L);

        assertThatThrownBy(() -> service.create(request))
                .isInstanceOf(ForbiddenException.class);
        verify(targiRepository, never()).save(any());
    }
}
