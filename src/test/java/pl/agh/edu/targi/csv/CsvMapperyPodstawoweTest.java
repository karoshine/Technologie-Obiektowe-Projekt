package pl.agh.edu.targi.csv;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.ByteArrayInputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import pl.agh.edu.targi.cennik.Strefa;
import pl.agh.edu.targi.cennik.TypStoiska;
import pl.agh.edu.targi.firma.RodzajUslugi;

class CsvMapperyPodstawoweTest {

    private final CsvService csvService = new CsvService();

    private <T> T roundTrip(CsvMapper<T> mapper, T obiekt) {
        byte[] bajty = csvService.eksportujDoBajtow(mapper, List.of(obiekt));
        List<T> wynik = csvService.importuj(mapper, new ByteArrayInputStream(bajty), mapper.nazwaZbioru() + ".csv");
        assertThat(wynik).hasSize(1);
        return wynik.getFirst();
    }

    @Test
    void biuroCsvMapper_obiektDoWierszaIObiekt_zwracaRownyObiekt() {
        BiuroCsvMapper mapper = new BiuroCsvMapper(null, null, null);
        BiuroCsvMapper.BiuroCsv biuro = new BiuroCsvMapper.BiuroCsv(
                "9876543210", "Krakowskie Biuro Targów", "ul. Reymonta 19", "30-059", "Kraków",
                "Anna Kowalska", "biuro@targipracy.pl");

        assertThat(roundTrip(mapper, biuro)).isEqualTo(biuro);
    }

    @Test
    void klientCsvMapper_zBranzaIBezBranzy_zwracaRownyObiekt() {
        KlientCsvMapper mapper = new KlientCsvMapper(null, null, null);
        KlientCsvMapper.KlientCsv zBranza = new KlientCsvMapper.KlientCsv(
                "1234567890", "Softex Sp. z o.o.", "ul. Długa 1", "30-001", "Kraków",
                "Jan Nowak", "hr@softex.pl", "IT");
        KlientCsvMapper.KlientCsv bezBranzy = new KlientCsvMapper.KlientCsv(
                "1112223334", "Firma Ogólna", "ul. Krótka 5", "00-001", "Warszawa",
                "Ewa Lis", "kontakt@firma.pl", null);

        assertThat(roundTrip(mapper, zBranza)).isEqualTo(zBranza);
        assertThat(roundTrip(mapper, bezBranzy)).isEqualTo(bezBranzy);
    }

    @Test
    void dostawcaCsvMapper_obiektDoWierszaIObiekt_zwracaRownyObiekt() {
        DostawcaCsvMapper mapper = new DostawcaCsvMapper(null, null, null);
        DostawcaCsvMapper.DostawcaCsv dostawca = new DostawcaCsvMapper.DostawcaCsv(
                "5556667778", "ExpoBud", "ul. Przemysłowa 12", "30-701", "Kraków",
                "Piotr Kot", "biuro@expobud.pl", RodzajUslugi.ZABUDOWA);

        assertThat(roundTrip(mapper, dostawca)).isEqualTo(dostawca);
    }

    @Test
    void cennikCsvMapper_obiektDoWierszaIObiekt_zwracaRownyObiekt() {
        CennikCsvMapper mapper = new CennikCsvMapper(null, null);
        CennikCsvMapper.CennikCsv pozycja = new CennikCsvMapper.CennikCsv(
                TypStoiska.STOISKO_ZABUDOWANE_PRZEZ_ORGANIZATORA,
                Strefa.PAWILON_CENTRALNY,
                new BigDecimal("650.00"));

        assertThat(roundTrip(mapper, pozycja)).isEqualTo(pozycja);
    }

    @Test
    void targiCsvMapper_obiektDoWierszaIObiekt_zwracaRownyObiekt() {
        TargiCsvMapper mapper = new TargiCsvMapper(null, null, null);
        TargiCsvMapper.TargiCsv targi = new TargiCsvMapper.TargiCsv(
                "Wiosenne Targi Pracy 2027",
                LocalDate.of(2027, 4, 15),
                LocalDate.of(2027, 4, 17),
                "9876543210");

        assertThat(roundTrip(mapper, targi)).isEqualTo(targi);
    }

    @Test
    void umowaCsvMapper_obiektDoWierszaIObiekt_zwracaRownyObiekt() {
        UmowaCsvMapper mapper = new UmowaCsvMapper(null, null, null, null, null);
        UmowaCsvMapper.UmowaCsv umowa = new UmowaCsvMapper.UmowaCsv(
                "UM/2027/0001",
                LocalDate.of(2027, 3, 1),
                "1234567890",
                "9876543210",
                "Wiosenne Targi Pracy 2027");

        assertThat(roundTrip(mapper, umowa)).isEqualTo(umowa);
    }
}
