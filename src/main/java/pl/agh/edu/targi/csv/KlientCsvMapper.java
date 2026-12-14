package pl.agh.edu.targi.csv;

import jakarta.validation.Validator;
import java.util.List;
import java.util.Optional;
import org.apache.commons.csv.CSVRecord;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import pl.agh.edu.targi.firma.AdresDto;
import pl.agh.edu.targi.firma.FirmaKlient;
import pl.agh.edu.targi.firma.FirmaKlientRepository;
import pl.agh.edu.targi.firma.FirmaKlientService;
import pl.agh.edu.targi.firma.KlientRequest;

@Component
public class KlientCsvMapper implements CsvZbior<KlientCsvMapper.KlientCsv> {

    public record KlientCsv(
            String nip,
            String nazwa,
            String ulica,
            String kodPocztowy,
            String miasto,
            String przedstawiciel,
            String email,
            String branza) {
    }

    private static final String[] NAGLOWKI = {
            "nip", "nazwa", "ulica", "kodPocztowy", "miasto", "przedstawiciel", "email", "branza"
    };

    private final FirmaKlientRepository repository;
    private final FirmaKlientService service;
    private final Validator validator;

    public KlientCsvMapper(FirmaKlientRepository repository, FirmaKlientService service, Validator validator) {
        this.repository = repository;
        this.service = service;
        this.validator = validator;
    }

    @Override
    public String nazwaZbioru() {
        return "klienci";
    }

    @Override
    public int kolejnoscImportu() {
        return 2;
    }

    @Override
    public String[] naglowki() {
        return NAGLOWKI.clone();
    }

    @Override
    public String[] doWiersza(KlientCsv obiekt) {
        return new String[]{
                obiekt.nip(),
                obiekt.nazwa(),
                obiekt.ulica(),
                obiekt.kodPocztowy(),
                obiekt.miasto(),
                obiekt.przedstawiciel(),
                obiekt.email(),
                CsvPola.pustyJesliNull(obiekt.branza())
        };
    }

    @Override
    public KlientCsv zWiersza(CSVRecord wiersz) {
        return new KlientCsv(
                CsvPola.wymagane(wiersz, "nip"),
                CsvPola.wymagane(wiersz, "nazwa"),
                CsvPola.wymagane(wiersz, "ulica"),
                CsvPola.wymagane(wiersz, "kodPocztowy"),
                CsvPola.wymagane(wiersz, "miasto"),
                CsvPola.wymagane(wiersz, "przedstawiciel"),
                CsvPola.wymagane(wiersz, "email"),
                CsvPola.opcjonalne(wiersz, "branza"));
    }

    @Override
    public List<KlientCsv> pobierzDoEksportu() {
        return repository.findAll(Sort.by("id")).stream()
                .map(k -> new KlientCsv(
                        k.getNip(),
                        k.getNazwa(),
                        k.getAdres().getUlica(),
                        k.getAdres().getKodPocztowy(),
                        k.getAdres().getMiasto(),
                        k.getPrzedstawiciel(),
                        k.getEmail(),
                        k.getBranza()))
                .toList();
    }

    @Override
    public boolean zapiszLubAktualizuj(KlientCsv rekord) {
        KlientRequest request = new KlientRequest(
                rekord.nazwa(),
                rekord.nip(),
                new AdresDto(rekord.ulica(), rekord.kodPocztowy(), rekord.miasto()),
                rekord.przedstawiciel(),
                rekord.email(),
                rekord.branza());
        CsvPola.waliduj(validator, request);

        Optional<FirmaKlient> istniejacy = repository.findByNip(rekord.nip());
        if (istniejacy.isPresent()) {
            service.update(istniejacy.get().getId(), request);
            return false;
        }
        service.create(request);
        return true;
    }
}
