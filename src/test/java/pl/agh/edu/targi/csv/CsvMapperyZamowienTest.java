package pl.agh.edu.targi.csv;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import pl.agh.edu.targi.cennik.Strefa;
import pl.agh.edu.targi.cennik.TypStoiska;
import pl.agh.edu.targi.naleznosc.StatusNaleznosci;

class CsvMapperyZamowienTest {

    private final CsvService csvService = new CsvService();

    private <T> T roundTrip(CsvMapper<T> mapper, T obiekt) {
        byte[] bajty = csvService.eksportujDoBajtow(mapper, List.of(obiekt));
        List<T> wynik = csvService.importuj(mapper, new ByteArrayInputStream(bajty), mapper.nazwaZbioru() + ".csv");
        assertThat(wynik).hasSize(1);
        return wynik.getFirst();
    }

    @Test
    void zamowienieStoiskaCsvMapper_zWykonawcaIBezWykonawcy_zwracaRownyObiekt() {
        ZamowienieStoiskaCsvMapper mapper = new ZamowienieStoiskaCsvMapper(
                null, null, null, null, null, null, null);
        ZamowienieStoiskaCsvMapper.ZamowienieStoiskaCsv zabudowane =
                new ZamowienieStoiskaCsvMapper.ZamowienieStoiskaCsv(
                        "ZAM/2027/0001", LocalDate.of(2027, 3, 10), "UM/2027/0001",
                        TypStoiska.STOISKO_ZABUDOWANE_PRZEZ_ORGANIZATORA, Strefa.PAWILON_CENTRALNY,
                        new BigDecimal("24.00"), "5556667778");
        ZamowienieStoiskaCsvMapper.ZamowienieStoiskaCsv wlasne =
                new ZamowienieStoiskaCsvMapper.ZamowienieStoiskaCsv(
                        "ZAM/2027/0002", LocalDate.of(2027, 3, 12), "UM/2027/0001",
                        TypStoiska.POWIERZCHNIA_POD_WLASNA_ZABUDOWE, Strefa.TEREN_ZEWNETRZNY,
                        new BigDecimal("15.50"), null);

        assertThat(roundTrip(mapper, zabudowane)).isEqualTo(zabudowane);
        assertThat(roundTrip(mapper, wlasne)).isEqualTo(wlasne);
    }

    @Test
    void naleznoscCsvMapper_oplaconaINieoplacona_zwracaRownyObiekt() {
        NaleznoscCsvMapper mapper = new NaleznoscCsvMapper(null, null);
        NaleznoscCsvMapper.NaleznoscCsv nieoplacona = new NaleznoscCsvMapper.NaleznoscCsv(
                "ZAM/2027/0001", new BigDecimal("14400.00"), LocalDate.of(2027, 3, 24),
                StatusNaleznosci.NIEOPLACONA, null);
        NaleznoscCsvMapper.NaleznoscCsv oplacona = new NaleznoscCsvMapper.NaleznoscCsv(
                "ZAM/2027/0002", new BigDecimal("6200.00"), LocalDate.of(2027, 3, 26),
                StatusNaleznosci.OPLACONA, LocalDate.of(2027, 3, 20));

        assertThat(roundTrip(mapper, nieoplacona)).isEqualTo(nieoplacona);
        assertThat(roundTrip(mapper, oplacona)).isEqualTo(oplacona);
    }
}
