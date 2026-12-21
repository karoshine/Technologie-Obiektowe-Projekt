package pl.agh.edu.targi.naleznosc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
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
import pl.agh.edu.targi.zamowienie.ZamowienieStoiska;

@ExtendWith(MockitoExtension.class)
class NaleznoscServiceTest {

    @Mock
    private NaleznoscRepository naleznoscRepository;

    private AktualnyUzytkownik aktualnyUzytkownik;
    private NaleznoscService service;

    @BeforeEach
    void setUp() {
        aktualnyUzytkownik = new AktualnyUzytkownik();
        service = new NaleznoscService(naleznoscRepository, new UprawnieniaService(aktualnyUzytkownik));
    }

    @AfterEach
    void tearDown() {
        aktualnyUzytkownik.wyczysc();
    }

    private static Naleznosc naleznosc(Long id, StatusNaleznosci status) {
        ZamowienieStoiska zamowienie = new ZamowienieStoiska("ZAM/2027/0001", LocalDate.of(2027, 4, 1), null,
                new BigDecimal("24.00"), null, null);
        ReflectionTestUtils.setField(zamowienie, "id", 10L);
        Naleznosc naleznosc = new Naleznosc(zamowienie, new BigDecimal("14400.00"), LocalDate.of(2027, 4, 15), status);
        ReflectionTestUtils.setField(naleznosc, "id", id);
        return naleznosc;
    }

    @Test
    void oplac_nieoplacona_zmieniaStatusIUstawiaDateOplaty() {
        Naleznosc naleznosc = naleznosc(1L, StatusNaleznosci.NIEOPLACONA);
        when(naleznoscRepository.findById(1L)).thenReturn(Optional.of(naleznosc));

        NaleznoscResponse wynik = service.oplac(1L);

        assertThat(wynik.status()).isEqualTo(StatusNaleznosci.OPLACONA);
        assertThat(wynik.dataOplaty()).isEqualTo(LocalDate.now());
        assertThat(naleznosc.getStatus()).isEqualTo(StatusNaleznosci.OPLACONA);
        assertThat(naleznosc.getDataOplaty()).isEqualTo(LocalDate.now());
    }

    @Test
    void oplac_juzOplacona_rzucaBusinessRuleException() {
        Naleznosc naleznosc = naleznosc(1L, StatusNaleznosci.OPLACONA);
        when(naleznoscRepository.findById(1L)).thenReturn(Optional.of(naleznosc));

        assertThatThrownBy(() -> service.oplac(1L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("już opłacona");
    }

    @Test
    void zmienTermin_nieoplacona_aktualizujeTermin() {
        Naleznosc naleznosc = naleznosc(1L, StatusNaleznosci.NIEOPLACONA);
        when(naleznoscRepository.findById(1L)).thenReturn(Optional.of(naleznosc));
        LocalDate nowyTermin = LocalDate.of(2027, 5, 1);

        NaleznoscResponse wynik = service.zmienTermin(1L, new ZmianaTerminuRequest(nowyTermin));

        assertThat(wynik.terminPlatnosci()).isEqualTo(nowyTermin);
        assertThat(naleznosc.getTerminPlatnosci()).isEqualTo(nowyTermin);
    }

    @Test
    void zmienTermin_oplacona_rzucaBusinessRuleException() {
        Naleznosc naleznosc = naleznosc(1L, StatusNaleznosci.OPLACONA);
        when(naleznoscRepository.findById(1L)).thenReturn(Optional.of(naleznosc));

        assertThatThrownBy(() -> service.zmienTermin(1L, new ZmianaTerminuRequest(LocalDate.of(2027, 5, 1))))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("opłaconej należności");
    }

    @Test
    void findAll_zFiltremStatusu_zwracaPrzefiltrowane() {
        when(naleznoscRepository.findByStatus(StatusNaleznosci.NIEOPLACONA))
                .thenReturn(List.of(naleznosc(2L, StatusNaleznosci.NIEOPLACONA)));

        List<NaleznoscResponse> wynik = service.findAll(StatusNaleznosci.NIEOPLACONA);

        assertThat(wynik).hasSize(1);
        assertThat(wynik.getFirst().status()).isEqualTo(StatusNaleznosci.NIEOPLACONA);
    }

    @Test
    void findById_nieistniejaceId_rzucaNotFoundException() {
        when(naleznoscRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(99L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Nie znaleziono: Należność o id 99");
    }

    @Test
    void operacje_rolaKsiegowosc_dozwolone() {
        Naleznosc nieoplacona1 = naleznosc(1L, StatusNaleznosci.NIEOPLACONA);
        Naleznosc nieoplacona2 = naleznosc(2L, StatusNaleznosci.NIEOPLACONA);
        when(naleznoscRepository.findAll(Sort.by("id"))).thenReturn(List.of(nieoplacona1, nieoplacona2));
        when(naleznoscRepository.findById(1L)).thenReturn(Optional.of(nieoplacona1));
        when(naleznoscRepository.findById(2L)).thenReturn(Optional.of(nieoplacona2));

        aktualnyUzytkownik.ustaw(new KontekstUzytkownika(RolaUzytkownika.KSIEGOWOSC, null));

        assertThat(service.findAll(null)).hasSize(2);
        assertThat(service.oplac(1L).status()).isEqualTo(StatusNaleznosci.OPLACONA);
        LocalDate nowyTermin = LocalDate.of(2027, 6, 1);
        assertThat(service.zmienTermin(2L, new ZmianaTerminuRequest(nowyTermin)).terminPlatnosci())
                .isEqualTo(nowyTermin);
    }

    @Test
    void operacje_rolaDostawca_rzucajaForbiddenException() {
        aktualnyUzytkownik.ustaw(new KontekstUzytkownika(RolaUzytkownika.DOSTAWCA, 5L));

        assertThatThrownBy(() -> service.findAll(null)).isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> service.findById(1L)).isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> service.oplac(1L)).isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> service.zmienTermin(1L, new ZmianaTerminuRequest(LocalDate.of(2027, 6, 1))))
                .isInstanceOf(ForbiddenException.class);
    }
}
