package pl.agh.edu.targi.csv;

import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.Set;
import java.util.stream.Collectors;
import org.apache.commons.csv.CSVRecord;
import pl.agh.edu.targi.common.BusinessRuleException;

final class CsvPola {

    private CsvPola() {
    }

    static String wymagane(CSVRecord wiersz, String kolumna) {
        String wartosc = wiersz.get(kolumna);
        if (wartosc == null || wartosc.isBlank()) {
            throw new IllegalArgumentException("brak wymaganego pola '" + kolumna + "'");
        }
        return wartosc;
    }

    static String opcjonalne(CSVRecord wiersz, String kolumna) {
        String wartosc = wiersz.get(kolumna);
        return (wartosc == null || wartosc.isEmpty()) ? null : wartosc;
    }

    static LocalDate wymaganaData(CSVRecord wiersz, String kolumna) {
        String tekst = wymagane(wiersz, kolumna);
        try {
            return LocalDate.parse(tekst);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("niepoprawna data w polu '" + kolumna + "': " + tekst, ex);
        }
    }

    static LocalDate opcjonalnaData(CSVRecord wiersz, String kolumna) {
        String tekst = opcjonalne(wiersz, kolumna);
        if (tekst == null) {
            return null;
        }
        try {
            return LocalDate.parse(tekst);
        } catch (DateTimeParseException ex) {
            throw new IllegalArgumentException("niepoprawna data w polu '" + kolumna + "': " + tekst, ex);
        }
    }

    static BigDecimal wymaganaKwota(CSVRecord wiersz, String kolumna) {
        String tekst = wymagane(wiersz, kolumna);
        try {
            return new BigDecimal(tekst);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("niepoprawna liczba w polu '" + kolumna + "': " + tekst, ex);
        }
    }

    static <E extends Enum<E>> E wymaganyEnum(CSVRecord wiersz, String kolumna, Class<E> typEnuma) {
        String tekst = wymagane(wiersz, kolumna);
        try {
            return Enum.valueOf(typEnuma, tekst);
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("nieznana wartość '" + tekst + "' w polu '" + kolumna + "'", ex);
        }
    }

    static String pustyJesliNull(Object wartosc) {
        return wartosc == null ? "" : wartosc.toString();
    }

    static String kwotaDoTekstu(BigDecimal wartosc) {
        return wartosc == null ? "" : wartosc.toPlainString();
    }

    static <T> void waliduj(Validator validator, T obiekt) {
        Set<ConstraintViolation<T>> naruszenia = validator.validate(obiekt);
        if (!naruszenia.isEmpty()) {
            String opis = naruszenia.stream()
                    .map(n -> n.getPropertyPath() + " " + n.getMessage())
                    .sorted()
                    .collect(Collectors.joining(", "));
            throw new BusinessRuleException("błąd walidacji (" + opis + ")");
        }
    }
}
