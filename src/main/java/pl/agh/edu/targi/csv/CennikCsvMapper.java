package pl.agh.edu.targi.csv;

import jakarta.validation.Validator;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.apache.commons.csv.CSVRecord;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import pl.agh.edu.targi.cennik.PozycjaCennika;
import pl.agh.edu.targi.cennik.PozycjaCennikaRepository;
import pl.agh.edu.targi.cennik.Strefa;
import pl.agh.edu.targi.cennik.TypStoiska;

@Component
public class CennikCsvMapper implements CsvZbior<CennikCsvMapper.CennikCsv> {

    public record CennikCsv(
            TypStoiska typStoiska,
            Strefa strefa,
            BigDecimal cenaZaM2) {
    }

    private static final String[] NAGLOWKI = {"typStoiska", "strefa", "cenaZaM2"};

    private final PozycjaCennikaRepository repository;
    private final Validator validator;

    public CennikCsvMapper(PozycjaCennikaRepository repository, Validator validator) {
        this.repository = repository;
        this.validator = validator;
    }

    @Override
    public String nazwaZbioru() {
        return "cennik";
    }

    @Override
    public int kolejnoscImportu() {
        return 4;
    }

    @Override
    public String[] naglowki() {
        return NAGLOWKI.clone();
    }

    @Override
    public String[] doWiersza(CennikCsv obiekt) {
        return new String[]{
                obiekt.typStoiska().name(),
                obiekt.strefa().name(),
                CsvPola.kwotaDoTekstu(obiekt.cenaZaM2())
        };
    }

    @Override
    public CennikCsv zWiersza(CSVRecord wiersz) {
        return new CennikCsv(
                CsvPola.wymaganyEnum(wiersz, "typStoiska", TypStoiska.class),
                CsvPola.wymaganyEnum(wiersz, "strefa", Strefa.class),
                CsvPola.wymaganaKwota(wiersz, "cenaZaM2"));
    }

    @Override
    public List<CennikCsv> pobierzDoEksportu() {
        return repository.findAll(Sort.by("id")).stream()
                .map(p -> new CennikCsv(p.getTypStoiska(), p.getStrefa(), p.getCenaZaM2()))
                .toList();
    }

    @Override
    public boolean zapiszLubAktualizuj(CennikCsv rekord) {
        PozycjaCennika kandydat = new PozycjaCennika(rekord.typStoiska(), rekord.strefa(), rekord.cenaZaM2());
        CsvPola.waliduj(validator, kandydat);

        Optional<PozycjaCennika> istniejaca = repository.findByTypStoiskaAndStrefa(
                rekord.typStoiska(), rekord.strefa());
        if (istniejaca.isPresent()) {
            istniejaca.get().setCenaZaM2(rekord.cenaZaM2());
            return false;
        }
        repository.save(kandydat);
        return true;
    }
}
