package pl.agh.edu.targi.umowa;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class NumerUmowyGeneratorTest {

    @Mock
    private UmowaRepository umowaRepository;

    private NumerUmowyGenerator generator;

    @BeforeEach
    void setUp() {
        generator = new NumerUmowyGenerator(umowaRepository);
    }

    private static Umowa umowaZNumerem(String numer) {
        return new Umowa(numer, LocalDate.of(2027, 3, 1), null, null, null);
    }

    @Test
    void nastepnyNumer_brakUmowWRoku_zwraca0001() {
        when(umowaRepository.findByNumerStartingWith("UM/2027/")).thenReturn(List.of());

        String numer = generator.nastepnyNumer(LocalDate.of(2027, 2, 10));

        assertThat(numer).isEqualTo("UM/2027/0001");
    }

    @Test
    void nastepnyNumer_istniejaUmowy_zwracaKolejnyPoNajwyzszym() {
        when(umowaRepository.findByNumerStartingWith("UM/2027/")).thenReturn(List.of(
                umowaZNumerem("UM/2027/0001"),
                umowaZNumerem("UM/2027/0004"),
                umowaZNumerem("UM/2027/0002")));

        String numer = generator.nastepnyNumer(LocalDate.of(2027, 5, 1));

        assertThat(numer).isEqualTo("UM/2027/0005");
    }

    @Test
    void nastepnyNumer_zachowujeZeraWiodace() {
        when(umowaRepository.findByNumerStartingWith("UM/2027/")).thenReturn(List.of(
                umowaZNumerem("UM/2027/0009")));

        String numer = generator.nastepnyNumer(LocalDate.of(2027, 6, 1));

        assertThat(numer).isEqualTo("UM/2027/0010");
    }

    @Test
    void nastepnyNumer_nowyRok_zaczynaOd0001() {
        when(umowaRepository.findByNumerStartingWith("UM/2028/")).thenReturn(List.of());

        String numer = generator.nastepnyNumer(LocalDate.of(2028, 1, 2));

        assertThat(numer).isEqualTo("UM/2028/0001");
    }
}
