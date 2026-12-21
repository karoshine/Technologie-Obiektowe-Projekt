package pl.agh.edu.targi.zamowienie;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class NumerZamowieniaGeneratorTest {

    @Mock
    private ZamowienieRepository zamowienieRepository;

    private NumerZamowieniaGenerator generator;

    @BeforeEach
    void setUp() {
        generator = new NumerZamowieniaGenerator(zamowienieRepository);
    }

    private static Zamowienie zamowienieZNumerem(String numer) {
        return new ZamowienieStoiska(numer, LocalDate.of(2027, 3, 1), null, new BigDecimal("10.00"), null, null);
    }

    @Test
    void nastepnyNumer_brakZamowienWRoku_zwraca0001() {
        when(zamowienieRepository.findByNumerStartingWith("ZAM/2027/")).thenReturn(List.of());

        String numer = generator.nastepnyNumer(LocalDate.of(2027, 4, 15));

        assertThat(numer).isEqualTo("ZAM/2027/0001");
    }

    @Test
    void nastepnyNumer_istniejaZamowienia_zwracaKolejnyPoNajwyzszym() {
        when(zamowienieRepository.findByNumerStartingWith("ZAM/2027/")).thenReturn(List.of(
                zamowienieZNumerem("ZAM/2027/0001"),
                zamowienieZNumerem("ZAM/2027/0005"),
                zamowienieZNumerem("ZAM/2027/0003")));

        String numer = generator.nastepnyNumer(LocalDate.of(2027, 5, 1));

        assertThat(numer).isEqualTo("ZAM/2027/0006");
    }

    @Test
    void nastepnyNumer_nowyRok_zaczynaOd0001() {
        when(zamowienieRepository.findByNumerStartingWith("ZAM/2028/")).thenReturn(List.of());

        String numer = generator.nastepnyNumer(LocalDate.of(2028, 1, 2));

        assertThat(numer).isEqualTo("ZAM/2028/0001");
    }
}
