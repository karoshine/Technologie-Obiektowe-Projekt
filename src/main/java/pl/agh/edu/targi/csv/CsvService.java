package pl.agh.edu.targi.csv;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.io.OutputStreamWriter;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.apache.commons.csv.CSVFormat;
import org.apache.commons.csv.CSVParser;
import org.apache.commons.csv.CSVPrinter;
import org.apache.commons.csv.CSVRecord;
import org.springframework.stereotype.Service;

@Service
public class CsvService {

    private static final byte[] UTF8_BOM = new byte[]{(byte) 0xEF, (byte) 0xBB, (byte) 0xBF};
    private static final char SEPARATOR = ';';

    public <T> void eksportuj(CsvMapper<T> mapper, List<T> obiekty, OutputStream wyjscie) {
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setDelimiter(SEPARATOR)
                .setHeader(mapper.naglowki())
                .get();
        try {
            wyjscie.write(UTF8_BOM);
            OutputStreamWriter writer = new OutputStreamWriter(wyjscie, StandardCharsets.UTF_8);
            CSVPrinter printer = new CSVPrinter(writer, format);
            for (T obiekt : obiekty) {
                printer.printRecord((Object[]) mapper.doWiersza(obiekt));
            }
            printer.flush();
        } catch (IOException ex) {
            throw new UncheckedIOException("Błąd zapisu danych CSV dla zbioru " + mapper.nazwaZbioru(), ex);
        }
    }

    public <T> byte[] eksportujDoBajtow(CsvMapper<T> mapper, List<T> obiekty) {
        ByteArrayOutputStream wyjscie = new ByteArrayOutputStream();
        eksportuj(mapper, obiekty, wyjscie);
        return wyjscie.toByteArray();
    }

    public <T> void eksportujDoPliku(CsvMapper<T> mapper, List<T> obiekty, Path plik) {
        try {
            Path katalog = plik.getParent();
            if (katalog != null) {
                Files.createDirectories(katalog);
            }
            try (OutputStream wyjscie = Files.newOutputStream(plik)) {
                eksportuj(mapper, obiekty, wyjscie);
            }
        } catch (IOException ex) {
            throw new UncheckedIOException("Nie udało się zapisać pliku CSV: " + plik, ex);
        }
    }

    public <T> List<T> importuj(CsvMapper<T> mapper, InputStream wejscie, String nazwaPliku) {
        return importujWiersze(mapper, wejscie, nazwaPliku).stream()
                .map(CsvWiersz::obiekt)
                .toList();
    }

    public <T> List<T> importujZPliku(CsvMapper<T> mapper, Path plik) {
        String nazwaPliku = plik.getFileName().toString();
        try (InputStream wejscie = Files.newInputStream(plik)) {
            return importuj(mapper, wejscie, nazwaPliku);
        } catch (IOException ex) {
            throw new UncheckedIOException("Nie udało się odczytać pliku CSV: " + plik, ex);
        }
    }

    public <T> List<CsvWiersz<T>> importujWierszeZPliku(CsvMapper<T> mapper, Path plik) {
        String nazwaPliku = plik.getFileName().toString();
        try (InputStream wejscie = Files.newInputStream(plik)) {
            return importujWiersze(mapper, wejscie, nazwaPliku);
        } catch (IOException ex) {
            throw new UncheckedIOException("Nie udało się odczytać pliku CSV: " + plik, ex);
        }
    }

    public <T> List<CsvWiersz<T>> importujWiersze(CsvMapper<T> mapper, InputStream wejscie, String nazwaPliku) {
        String tresc = wczytajUtf8BezBom(wejscie, nazwaPliku);
        CSVFormat format = CSVFormat.DEFAULT.builder()
                .setDelimiter(SEPARATOR)
                .setHeader()
                .setSkipHeaderRecord(true)
                .get();

        try (CSVParser parser = CSVParser.parse(tresc, format)) {
            zweryfikujNaglowki(mapper, parser.getHeaderNames(), nazwaPliku);
            List<CsvWiersz<T>> wynik = new ArrayList<>();
            for (CSVRecord rekord : parser) {
                long numerWiersza = rekord.getRecordNumber() + 1;
                if (rekord.size() != mapper.naglowki().length) {
                    throw new CsvImportException(nazwaPliku, numerWiersza,
                            "oczekiwano " + mapper.naglowki().length + " kolumn, otrzymano " + rekord.size());
                }
                try {
                    wynik.add(new CsvWiersz<>(numerWiersza, mapper.zWiersza(rekord)));
                } catch (CsvImportException ex) {
                    throw ex;
                } catch (RuntimeException ex) {
                    throw new CsvImportException(nazwaPliku, numerWiersza, ex.getMessage(), ex);
                }
            }
            return wynik;
        } catch (IOException ex) {
            throw new CsvImportException(nazwaPliku, 1, "nieprawidłowy format pliku CSV: " + ex.getMessage(), ex);
        }
    }

    private <T> void zweryfikujNaglowki(CsvMapper<T> mapper, List<String> naglowkiPliku, String nazwaPliku) {
        List<String> oczekiwane = Arrays.asList(mapper.naglowki());
        if (!oczekiwane.equals(naglowkiPliku)) {
            throw new CsvImportException(nazwaPliku, 1,
                    "nieprawidłowe nagłówki kolumn (oczekiwano: " + String.join(";", oczekiwane) + ")");
        }
    }

    private String wczytajUtf8BezBom(InputStream wejscie, String nazwaPliku) {
        try {
            String tresc = new String(wejscie.readAllBytes(), StandardCharsets.UTF_8);
            if (tresc.startsWith("\uFEFF")) {
                return tresc.substring(1);
            }
            return tresc;
        } catch (IOException ex) {
            throw new CsvImportException(nazwaPliku, 1, "błąd odczytu strumienia pliku", ex);
        }
    }
}
