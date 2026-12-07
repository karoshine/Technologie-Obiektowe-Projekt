package pl.agh.edu.targi.csv;

import jakarta.validation.Validator;
import java.util.List;
import java.util.Optional;
import org.apache.commons.csv.CSVRecord;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import pl.agh.edu.targi.firma.AdresDto;
import pl.agh.edu.targi.firma.BiuroRequest;
import pl.agh.edu.targi.firma.BiuroTargow;
import pl.agh.edu.targi.firma.BiuroTargowRepository;
import pl.agh.edu.targi.firma.BiuroTargowService;

@Component
public class BiuroCsvMapper implements CsvZbior<BiuroCsvMapper.BiuroCsv> {

    public record BiuroCsv(
            String nip,
            String nazwa,
            String ulica,
            String kodPocztowy,
            String miasto,
            String przedstawiciel,
            String email) {
    }

    private static final String[] NAGLOWKI = {
            "nip", "nazwa", "ulica", "kodPocztowy", "miasto", "przedstawiciel", "email"
    };

    private final BiuroTargowRepository repository;
    private final BiuroTargowService service;
    private final Validator validator;

    public BiuroCsvMapper(BiuroTargowRepository repository, BiuroTargowService service, Validator validator) {
        this.repository = repository;
        this.service = service;
        this.validator = validator;
    }

    @Override
    public String nazwaZbioru() {
        return "biura";
    }

    @Override
    public int kolejnoscImportu() {
        return 1;
    }

    @Override
    public String[] naglowki() {
        return NAGLOWKI.clone();
    }

    @Override
    public String[] doWiersza(BiuroCsv obiekt) {
        return new String[]{
                obiekt.nip(),
                obiekt.nazwa(),
                obiekt.ulica(),
                obiekt.kodPocztowy(),
                obiekt.miasto(),
                obiekt.przedstawiciel(),
                obiekt.email()
        };
    }

    @Override
    public BiuroCsv zWiersza(CSVRecord wiersz) {
        return new BiuroCsv(
                CsvPola.wymagane(wiersz, "nip"),
                CsvPola.wymagane(wiersz, "nazwa"),
                CsvPola.wymagane(wiersz, "ulica"),
                CsvPola.wymagane(wiersz, "kodPocztowy"),
                CsvPola.wymagane(wiersz, "miasto"),
                CsvPola.wymagane(wiersz, "przedstawiciel"),
                CsvPola.wymagane(wiersz, "email"));
    }

    @Override
    public List<BiuroCsv> pobierzDoEksportu() {
        return repository.findAll(Sort.by("id")).stream()
                .map(b -> new BiuroCsv(
                        b.getNip(),
                        b.getNazwa(),
                        b.getAdres().getUlica(),
                        b.getAdres().getKodPocztowy(),
                        b.getAdres().getMiasto(),
                        b.getPrzedstawiciel(),
                        b.getEmail()))
                .toList();
    }

    @Override
    public boolean zapiszLubAktualizuj(BiuroCsv rekord) {
        BiuroRequest request = new BiuroRequest(
                rekord.nazwa(),
                rekord.nip(),
                new AdresDto(rekord.ulica(), rekord.kodPocztowy(), rekord.miasto()),
                rekord.przedstawiciel(),
                rekord.email());
        CsvPola.waliduj(validator, request);

        Optional<BiuroTargow> istniejace = repository.findByNip(rekord.nip());
        if (istniejace.isPresent()) {
            service.update(istniejace.get().getId(), request);
            return false;
        }
        service.create(request);
        return true;
    }
}
