package pl.agh.edu.targi.cennik;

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
import pl.agh.edu.targi.zamowienie.ZamowienieStoiskaRepository;

@ExtendWith(MockitoExtension.class)
class PozycjaCennikaServiceTest {

    @Mock
    private PozycjaCennikaRepository repository;

    @Mock
    private ZamowienieStoiskaRepository zamowienieStoiskaRepository;

    private AktualnyUzytkownik aktualnyUzytkownik;
    private PozycjaCennikaService service;

    @BeforeEach
    void setUp() {
        aktualnyUzytkownik = new AktualnyUzytkownik();
        service = new PozycjaCennikaService(repository, zamowienieStoiskaRepository,
                new UprawnieniaService(aktualnyUzytkownik));
    }

    @AfterEach
    void tearDown() {
        aktualnyUzytkownik.wyczysc();
    }

    private static PozycjaCennika pozycja(Long id, TypStoiska typ, Strefa strefa, String cena) {
        PozycjaCennika encja = new PozycjaCennika(typ, strefa, new BigDecimal(cena));
        ReflectionTestUtils.setField(encja, "id", id);
        return encja;
    }

    @Test
    void create_nowaPara_zapisujeCeneZeSkala2() {
        PozycjaCennikaRequest request = new PozycjaCennikaRequest(
                TypStoiska.STOISKO_ZABUDOWANE_PRZEZ_ORGANIZATORA,
                Strefa.PAWILON_CENTRALNY,
                new BigDecimal("600.555"));
        when(repository.findByTypStoiskaAndStrefa(request.typStoiska(), request.strefa()))
                .thenReturn(Optional.empty());
        when(repository.save(any(PozycjaCennika.class))).thenAnswer(wywolanie -> {
            PozycjaCennika p = wywolanie.getArgument(0);
            ReflectionTestUtils.setField(p, "id", 1L);
            return p;
        });

        PozycjaCennikaResponse wynik = service.create(request);

        assertThat(wynik.id()).isEqualTo(1L);
        assertThat(wynik.cenaZaM2()).isEqualTo(new BigDecimal("600.56"));
    }

    @Test
    void create_duplikatPary_rzucaBusinessRuleException() {
        PozycjaCennikaRequest request = new PozycjaCennikaRequest(
                TypStoiska.STOISKO_ZABUDOWANE_PRZEZ_ORGANIZATORA,
                Strefa.PAWILON_CENTRALNY,
                new BigDecimal("600.00"));
        when(repository.findByTypStoiskaAndStrefa(request.typStoiska(), request.strefa()))
                .thenReturn(Optional.of(pozycja(1L, request.typStoiska(), request.strefa(), "550.00")));

        assertThatThrownBy(() -> service.create(request))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("już istnieje");
        verify(repository, never()).save(any());
    }

    @Test
    void update_zmianaCenyTejSamejPozycji_aktualizujeCene() {
        PozycjaCennika istniejaca = pozycja(
                1L, TypStoiska.STOISKO_ZABUDOWANE_PRZEZ_ORGANIZATORA, Strefa.PAWILON_CENTRALNY, "600.00");
        when(repository.findById(1L)).thenReturn(Optional.of(istniejaca));
        when(repository.findByTypStoiskaAndStrefa(
                TypStoiska.STOISKO_ZABUDOWANE_PRZEZ_ORGANIZATORA, Strefa.PAWILON_CENTRALNY))
                .thenReturn(Optional.of(istniejaca));

        PozycjaCennikaResponse wynik = service.update(1L, new PozycjaCennikaRequest(
                TypStoiska.STOISKO_ZABUDOWANE_PRZEZ_ORGANIZATORA,
                Strefa.PAWILON_CENTRALNY,
                new BigDecimal("650.00")));

        assertThat(wynik.cenaZaM2()).isEqualByComparingTo("650.00");
        assertThat(istniejaca.getCenaZaM2()).isEqualByComparingTo("650.00");
    }

    @Test
    void update_paraZajetaPrzezInnaPozycje_rzucaBusinessRuleException() {
        PozycjaCennika edytowana = pozycja(
                1L, TypStoiska.POWIERZCHNIA_POD_WLASNA_ZABUDOWE, Strefa.PAWILON_BOCZNY, "300.00");
        PozycjaCennika inna = pozycja(
                2L, TypStoiska.STOISKO_ZABUDOWANE_PRZEZ_ORGANIZATORA, Strefa.PAWILON_CENTRALNY, "600.00");
        when(repository.findById(1L)).thenReturn(Optional.of(edytowana));
        when(repository.findByTypStoiskaAndStrefa(
                TypStoiska.STOISKO_ZABUDOWANE_PRZEZ_ORGANIZATORA, Strefa.PAWILON_CENTRALNY))
                .thenReturn(Optional.of(inna));

        assertThatThrownBy(() -> service.update(1L, new PozycjaCennikaRequest(
                TypStoiska.STOISKO_ZABUDOWANE_PRZEZ_ORGANIZATORA,
                Strefa.PAWILON_CENTRALNY,
                new BigDecimal("620.00"))))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void findById_nieistniejaceId_rzucaNotFoundException() {
        when(repository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(99L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Nie znaleziono: Pozycja cennika o id 99");
    }

    @Test
    void delete_pozycjaUzytaWZamowieniu_rzucaBusinessRuleException() {
        PozycjaCennika istniejaca = pozycja(
                1L, TypStoiska.STOISKO_ZABUDOWANE_PRZEZ_ORGANIZATORA, Strefa.PAWILON_CENTRALNY, "600.00");
        when(repository.findById(1L)).thenReturn(Optional.of(istniejaca));
        when(zamowienieStoiskaRepository.existsByPozycjaCennikaId(1L)).thenReturn(true);

        assertThatThrownBy(() -> service.delete(1L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("zamówieniu");
        verify(repository, never()).delete(any());
    }

    @Test
    void delete_pozycjaNieuzyta_usuwaPozycje() {
        PozycjaCennika istniejaca = pozycja(
                1L, TypStoiska.STOISKO_ZABUDOWANE_PRZEZ_ORGANIZATORA, Strefa.PAWILON_CENTRALNY, "600.00");
        when(repository.findById(1L)).thenReturn(Optional.of(istniejaca));
        when(zamowienieStoiskaRepository.existsByPozycjaCennikaId(1L)).thenReturn(false);

        service.delete(1L);

        verify(repository).delete(istniejaca);
    }

    @Test
    void zapis_rolaKsiegowosc_rzucaForbiddenException() {
        aktualnyUzytkownik.ustaw(new KontekstUzytkownika(RolaUzytkownika.KSIEGOWOSC, null));
        PozycjaCennikaRequest request = new PozycjaCennikaRequest(
                TypStoiska.STOISKO_ZABUDOWANE_PRZEZ_ORGANIZATORA,
                Strefa.PAWILON_CENTRALNY,
                new BigDecimal("600.00"));

        assertThatThrownBy(() -> service.create(request))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> service.update(1L, request))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> service.delete(1L))
                .isInstanceOf(ForbiddenException.class);
        verify(repository, never()).save(any());
        verify(repository, never()).delete(any());
    }

    @Test
    void zapis_rolaDostawca_rzucaForbiddenException() {
        aktualnyUzytkownik.ustaw(new KontekstUzytkownika(RolaUzytkownika.DOSTAWCA, 4L));
        PozycjaCennikaRequest request = new PozycjaCennikaRequest(
                TypStoiska.STOISKO_ZABUDOWANE_PRZEZ_ORGANIZATORA,
                Strefa.PAWILON_CENTRALNY,
                new BigDecimal("600.00"));

        assertThatThrownBy(() -> service.create(request))
                .isInstanceOf(ForbiddenException.class);
        verify(repository, never()).save(any());
    }

    @Test
    void findAll_rolaDostawca_dozwolony() {
        PozycjaCennika encja = pozycja(
                1L, TypStoiska.STOISKO_ZABUDOWANE_PRZEZ_ORGANIZATORA, Strefa.PAWILON_CENTRALNY, "600.00");
        when(repository.findAll(any(Sort.class))).thenReturn(List.of(encja));
        aktualnyUzytkownik.ustaw(new KontekstUzytkownika(RolaUzytkownika.DOSTAWCA, 4L));

        assertThat(service.findAll()).hasSize(1);
    }
}
