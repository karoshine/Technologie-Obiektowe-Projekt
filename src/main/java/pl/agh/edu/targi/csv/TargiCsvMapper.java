package pl.agh.edu.targi.csv;

import jakarta.validation.Validator;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import org.apache.commons.csv.CSVRecord;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import pl.agh.edu.targi.common.BusinessRuleException;
import pl.agh.edu.targi.common.NotFoundException;
import pl.agh.edu.targi.firma.BiuroTargow;
import pl.agh.edu.targi.firma.BiuroTargowRepository;
import pl.agh.edu.targi.targi.Targi;
import pl.agh.edu.targi.targi.TargiRepository;

@Component
public class TargiCsvMapper implements CsvZbior<TargiCsvMapper.TargiCsv> {

    public record TargiCsv(
            String nazwa,
            LocalDate dataOd,
            LocalDate dataDo,
            String nipBiura) {
    }

    private static final String[] NAGLOWKI = {"nazwa", "dataOd", "dataDo", "nipBiura"};

    private final TargiRepository targiRepository;
    private final BiuroTargowRepository biuroRepository;
    private final Validator validator;

    public TargiCsvMapper(TargiRepository targiRepository, BiuroTargowRepository biuroRepository, Validator validator) {
        this.targiRepository = targiRepository;
        this.biuroRepository = biuroRepository;
        this.validator = validator;
    }

    @Override
    public String nazwaZbioru() {
        return "targi";
    }

    @Override
    public int kolejnoscImportu() {
        return 5;
    }

    @Override
    public String[] naglowki() {
        return NAGLOWKI.clone();
    }

    @Override
    public String[] doWiersza(TargiCsv obiekt) {
        return new String[]{
                obiekt.nazwa(),
                obiekt.dataOd().toString(),
                obiekt.dataDo().toString(),
                obiekt.nipBiura()
        };
    }

    @Override
    public TargiCsv zWiersza(CSVRecord wiersz) {
        return new TargiCsv(
                CsvPola.wymagane(wiersz, "nazwa"),
                CsvPola.wymaganaData(wiersz, "dataOd"),
                CsvPola.wymaganaData(wiersz, "dataDo"),
                CsvPola.wymagane(wiersz, "nipBiura"));
    }

    @Override
    public List<TargiCsv> pobierzDoEksportu() {
        return targiRepository.findAll(Sort.by("id")).stream()
                .map(t -> new TargiCsv(t.getNazwa(), t.getDataOd(), t.getDataDo(), t.getBiuro().getNip()))
                .toList();
    }

    @Override
    public boolean zapiszLubAktualizuj(TargiCsv rekord) {
        if (rekord.dataOd().isAfter(rekord.dataDo())) {
            throw new BusinessRuleException("Data rozpoczęcia targów nie może być późniejsza niż data zakończenia");
        }
        BiuroTargow biuro = biuroRepository.findByNip(rekord.nipBiura())
                .orElseThrow(() -> new NotFoundException("Nie znaleziono biura targów o NIP " + rekord.nipBiura()));

        Targi kandydat = new Targi(rekord.nazwa(), rekord.dataOd(), rekord.dataDo(), biuro);
        CsvPola.waliduj(validator, kandydat);

        Optional<Targi> istniejace = targiRepository.findByNazwa(rekord.nazwa());
        if (istniejace.isPresent()) {
            Targi encja = istniejace.get();
            encja.setDataOd(rekord.dataOd());
            encja.setDataDo(rekord.dataDo());
            encja.setBiuro(biuro);
            return false;
        }
        targiRepository.save(kandydat);
        return true;
    }
}
