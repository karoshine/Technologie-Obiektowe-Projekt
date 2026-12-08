package pl.agh.edu.targi.csv;

import jakarta.validation.Validator;
import java.util.List;
import java.util.Optional;
import org.apache.commons.csv.CSVRecord;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import pl.agh.edu.targi.firma.AdresDto;
import pl.agh.edu.targi.firma.DostawcaRequest;
import pl.agh.edu.targi.firma.DostawcaUslug;
import pl.agh.edu.targi.firma.DostawcaUslugRepository;
import pl.agh.edu.targi.firma.DostawcaUslugService;
import pl.agh.edu.targi.firma.RodzajUslugi;

@Component
public class DostawcaCsvMapper implements CsvZbior<DostawcaCsvMapper.DostawcaCsv> {

    public record DostawcaCsv(
            String nip,
            String nazwa,
            String ulica,
            String kodPocztowy,
            String miasto,
            String przedstawiciel,
            String email,
            RodzajUslugi rodzajUslug) {
    }

    private static final String[] NAGLOWKI = {
            "nip", "nazwa", "ulica", "kodPocztowy", "miasto", "przedstawiciel", "email", "rodzajUslug"
    };

    private final DostawcaUslugRepository repository;
    private final DostawcaUslugService service;
    private final Validator validator;

    public DostawcaCsvMapper(DostawcaUslugRepository repository, DostawcaUslugService service, Validator validator) {
        this.repository = repository;
        this.service = service;
        this.validator = validator;
    }

    @Override
    public String nazwaZbioru() {
        return "dostawcy";
    }

    @Override
    public int kolejnoscImportu() {
        return 3;
    }

    @Override
    public String[] naglowki() {
        return NAGLOWKI.clone();
    }

    @Override
    public String[] doWiersza(DostawcaCsv obiekt) {
        return new String[]{
                obiekt.nip(),
                obiekt.nazwa(),
                obiekt.ulica(),
                obiekt.kodPocztowy(),
                obiekt.miasto(),
                obiekt.przedstawiciel(),
                obiekt.email(),
                obiekt.rodzajUslug().name()
        };
    }

    @Override
    public DostawcaCsv zWiersza(CSVRecord wiersz) {
        return new DostawcaCsv(
                CsvPola.wymagane(wiersz, "nip"),
                CsvPola.wymagane(wiersz, "nazwa"),
                CsvPola.wymagane(wiersz, "ulica"),
                CsvPola.wymagane(wiersz, "kodPocztowy"),
                CsvPola.wymagane(wiersz, "miasto"),
                CsvPola.wymagane(wiersz, "przedstawiciel"),
                CsvPola.wymagane(wiersz, "email"),
                CsvPola.wymaganyEnum(wiersz, "rodzajUslug", RodzajUslugi.class));
    }

    @Override
    public List<DostawcaCsv> pobierzDoEksportu() {
        return repository.findAll(Sort.by("id")).stream()
                .map(d -> new DostawcaCsv(
                        d.getNip(),
                        d.getNazwa(),
                        d.getAdres().getUlica(),
                        d.getAdres().getKodPocztowy(),
                        d.getAdres().getMiasto(),
                        d.getPrzedstawiciel(),
                        d.getEmail(),
                        d.getRodzajUslugi()))
                .toList();
    }

    @Override
    public boolean zapiszLubAktualizuj(DostawcaCsv rekord) {
        DostawcaRequest request = new DostawcaRequest(
                rekord.nazwa(),
                rekord.nip(),
                new AdresDto(rekord.ulica(), rekord.kodPocztowy(), rekord.miasto()),
                rekord.przedstawiciel(),
                rekord.email(),
                rekord.rodzajUslug());
        CsvPola.waliduj(validator, request);

        Optional<DostawcaUslug> istniejacy = repository.findByNip(rekord.nip());
        if (istniejacy.isPresent()) {
            service.update(istniejacy.get().getId(), request);
            return false;
        }
        service.create(request);
        return true;
    }
}
