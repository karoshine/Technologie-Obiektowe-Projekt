package pl.agh.edu.targi.csv;

import jakarta.validation.Validator;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.apache.commons.csv.CSVRecord;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import pl.agh.edu.targi.common.BusinessRuleException;
import pl.agh.edu.targi.common.NotFoundException;
import pl.agh.edu.targi.naleznosc.Naleznosc;
import pl.agh.edu.targi.naleznosc.NaleznoscRepository;
import pl.agh.edu.targi.naleznosc.StatusNaleznosci;

@Component
public class NaleznoscCsvMapper implements CsvZbior<NaleznoscCsvMapper.NaleznoscCsv> {

    public record NaleznoscCsv(
            String numerZamowienia,
            BigDecimal kwota,
            LocalDate terminPlatnosci,
            StatusNaleznosci status,
            LocalDate dataOplaty) {
    }

    private static final String[] NAGLOWKI = {
            "numerZamowienia", "kwota", "terminPlatnosci", "status", "dataOplaty"
    };

    private final NaleznoscRepository naleznoscRepository;
    private final Validator validator;

    public NaleznoscCsvMapper(NaleznoscRepository naleznoscRepository, Validator validator) {
        this.naleznoscRepository = naleznoscRepository;
        this.validator = validator;
    }

    @Override
    public String nazwaZbioru() {
        return "naleznosci";
    }

    @Override
    public int kolejnoscImportu() {
        return 8;
    }

    @Override
    public String[] naglowki() {
        return NAGLOWKI.clone();
    }

    @Override
    public String[] doWiersza(NaleznoscCsv obiekt) {
        return new String[]{
                obiekt.numerZamowienia(),
                CsvPola.kwotaDoTekstu(obiekt.kwota()),
                obiekt.terminPlatnosci().toString(),
                obiekt.status().name(),
                CsvPola.pustyJesliNull(obiekt.dataOplaty())
        };
    }

    @Override
    public NaleznoscCsv zWiersza(CSVRecord wiersz) {
        return new NaleznoscCsv(
                CsvPola.wymagane(wiersz, "numerZamowienia"),
                CsvPola.wymaganaKwota(wiersz, "kwota"),
                CsvPola.wymaganaData(wiersz, "terminPlatnosci"),
                CsvPola.wymaganyEnum(wiersz, "status", StatusNaleznosci.class),
                CsvPola.opcjonalnaData(wiersz, "dataOplaty"));
    }

    @Override
    public List<NaleznoscCsv> pobierzDoEksportu() {
        return naleznoscRepository.findAll(Sort.by("id")).stream()
                .map(n -> new NaleznoscCsv(
                        n.getZamowienie().getNumer(),
                        n.getKwota(),
                        n.getTerminPlatnosci(),
                        n.getStatus(),
                        n.getDataOplaty()))
                .toList();
    }

    @Override
    public boolean zapiszLubAktualizuj(NaleznoscCsv rekord) {
        Naleznosc naleznosc = naleznoscRepository.findByZamowienieNumer(rekord.numerZamowienia())
                .orElseThrow(() -> new NotFoundException(
                        "Nie znaleziono należności dla zamówienia o numerze " + rekord.numerZamowienia()));

        if (rekord.status() == StatusNaleznosci.OPLACONA && rekord.dataOplaty() == null) {
            throw new BusinessRuleException("Opłacona należność wymaga podania daty opłaty");
        }
        if (rekord.status() == StatusNaleznosci.NIEOPLACONA && rekord.dataOplaty() != null) {
            throw new BusinessRuleException("Nieopłacona należność nie może mieć ustawionej daty opłaty");
        }

        naleznosc.setTerminPlatnosci(rekord.terminPlatnosci());
        naleznosc.setStatus(rekord.status());
        naleznosc.setDataOplaty(rekord.dataOplaty());
        CsvPola.waliduj(validator, naleznosc);
        return false;
    }
}
