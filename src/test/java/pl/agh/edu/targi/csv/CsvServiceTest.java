package pl.agh.edu.targi.csv;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.io.ByteArrayInputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import org.apache.commons.csv.CSVRecord;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class CsvServiceTest {

    private record PrzykladowyWiersz(String nazwa, String opis, Integer liczba) {
    }

    private static final CsvMapper<PrzykladowyWiersz> MAPPER = new CsvMapper<>() {
        @Override
        public String nazwaZbioru() {
            return "przyklad";
        }

        @Override
        public String[] naglowki() {
            return new String[]{"nazwa", "opis", "liczba"};
        }

        @Override
        public String[] doWiersza(PrzykladowyWiersz obiekt) {
            return new String[]{
                    obiekt.nazwa(),
                    obiekt.opis() != null ? obiekt.opis() : "",
                    obiekt.liczba() != null ? obiekt.liczba().toString() : ""
            };
        }

        @Override
        public PrzykladowyWiersz zWiersza(CSVRecord wiersz) {
            String nazwa = wiersz.get("nazwa");
            String opis = wiersz.get("opis").isEmpty() ? null : wiersz.get("opis");
            String liczbaTekst = wiersz.get("liczba");
            Integer liczba = liczbaTekst.isEmpty() ? null : Integer.valueOf(liczbaTekst);
            return new PrzykladowyWiersz(nazwa, opis, liczba);
        }
    };

    private final CsvService csvService = new CsvService();

    @Test
    void eksportIImport_znakiSpecjalneIPolskieZnaki_zachowujeDaneIBom() {
        List<PrzykladowyWiersz> wejscie = List.of(
                new PrzykladowyWiersz("Spółka „Żółć”; S.A.", "Stoisko 12,5 m²; \"VIP\", sektor A", 42),
                new PrzykladowyWiersz("Firma Łódź-Śródmieście", null, null));

        byte[] bajty = csvService.eksportujDoBajtow(MAPPER, wejscie);

        assertThat(bajty[0]).isEqualTo((byte) 0xEF);
        assertThat(bajty[1]).isEqualTo((byte) 0xBB);
        assertThat(bajty[2]).isEqualTo((byte) 0xBF);

        List<PrzykladowyWiersz> wynik = csvService.importuj(
                MAPPER, new ByteArrayInputStream(bajty), "przyklad.csv");

        assertThat(wynik).isEqualTo(wejscie);
    }

    @Test
    void importuj_plikBezBom_wczytujePoprawnie() {
        String csvBezBom = "nazwa;opis;liczba\nTest;Zwykły opis;7\n";

        List<PrzykladowyWiersz> wynik = csvService.importuj(
                MAPPER, new ByteArrayInputStream(csvBezBom.getBytes(StandardCharsets.UTF_8)), "przyklad.csv");

        assertThat(wynik).containsExactly(new PrzykladowyWiersz("Test", "Zwykły opis", 7));
    }

    @Test
    void eksportDoPlikuIImportZPliku_zapisujeIOdczytuje(@TempDir Path katalog) {
        Path plik = katalog.resolve("podkatalog/przyklad.csv");
        List<PrzykladowyWiersz> dane = List.of(new PrzykladowyWiersz("Kraków", "Targi; 2027", 10));

        csvService.eksportujDoPliku(MAPPER, dane, plik);
        List<PrzykladowyWiersz> odczytane = csvService.importujZPliku(MAPPER, plik);

        assertThat(odczytane).isEqualTo(dane);
    }

    @Test
    void importuj_bladKonwersjiWWierszu_rzucaWyjatekZNazwaPlikuINumeremWiersza() {
        String blednyCsv = """
                nazwa;opis;liczba
                Poprawny;OK;10
                Bledny;Zla liczba;nie-liczba
                """;

        assertThatThrownBy(() -> csvService.importuj(
                MAPPER, new ByteArrayInputStream(blednyCsv.getBytes(StandardCharsets.UTF_8)), "przyklad.csv"))
                .isInstanceOf(CsvImportException.class)
                .hasMessageStartingWith("plik przyklad.csv, wiersz 3:");
    }
}
