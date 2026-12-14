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
import pl.agh.edu.targi.firma.FirmaKlient;
import pl.agh.edu.targi.firma.FirmaKlientRepository;
import pl.agh.edu.targi.targi.Targi;
import pl.agh.edu.targi.targi.TargiRepository;
import pl.agh.edu.targi.umowa.Umowa;
import pl.agh.edu.targi.umowa.UmowaRepository;

@Component
public class UmowaCsvMapper implements CsvZbior<UmowaCsvMapper.UmowaCsv> {

    public record UmowaCsv(
            String numer,
            LocalDate dataZawarcia,
            String nipKlienta,
            String nipBiura,
            String nazwaTargow) {
    }

    private static final String[] NAGLOWKI = {"numer", "dataZawarcia", "nipKlienta", "nipBiura", "nazwaTargow"};

    private final UmowaRepository umowaRepository;
    private final FirmaKlientRepository klientRepository;
    private final BiuroTargowRepository biuroRepository;
    private final TargiRepository targiRepository;
    private final Validator validator;

    public UmowaCsvMapper(
            UmowaRepository umowaRepository,
            FirmaKlientRepository klientRepository,
            BiuroTargowRepository biuroRepository,
            TargiRepository targiRepository,
            Validator validator) {
        this.umowaRepository = umowaRepository;
        this.klientRepository = klientRepository;
        this.biuroRepository = biuroRepository;
        this.targiRepository = targiRepository;
        this.validator = validator;
    }

    @Override
    public String nazwaZbioru() {
        return "umowy";
    }

    @Override
    public int kolejnoscImportu() {
        return 6;
    }

    @Override
    public String[] naglowki() {
        return NAGLOWKI.clone();
    }

    @Override
    public String[] doWiersza(UmowaCsv obiekt) {
        return new String[]{
                obiekt.numer(),
                obiekt.dataZawarcia().toString(),
                obiekt.nipKlienta(),
                obiekt.nipBiura(),
                obiekt.nazwaTargow()
        };
    }

    @Override
    public UmowaCsv zWiersza(CSVRecord wiersz) {
        return new UmowaCsv(
                CsvPola.wymagane(wiersz, "numer"),
                CsvPola.wymaganaData(wiersz, "dataZawarcia"),
                CsvPola.wymagane(wiersz, "nipKlienta"),
                CsvPola.wymagane(wiersz, "nipBiura"),
                CsvPola.wymagane(wiersz, "nazwaTargow"));
    }

    @Override
    public List<UmowaCsv> pobierzDoEksportu() {
        return umowaRepository.findAll(Sort.by("id")).stream()
                .map(u -> new UmowaCsv(
                        u.getNumer(),
                        u.getDataZawarcia(),
                        u.getKlient().getNip(),
                        u.getBiuro().getNip(),
                        u.getTargi().getNazwa()))
                .toList();
    }

    @Override
    public boolean zapiszLubAktualizuj(UmowaCsv rekord) {
        FirmaKlient klient = klientRepository.findByNip(rekord.nipKlienta())
                .orElseThrow(() -> new NotFoundException("Nie znaleziono klienta o NIP " + rekord.nipKlienta()));
        BiuroTargow biuro = biuroRepository.findByNip(rekord.nipBiura())
                .orElseThrow(() -> new NotFoundException("Nie znaleziono biura targów o NIP " + rekord.nipBiura()));
        Targi targi = targiRepository.findByNazwa(rekord.nazwaTargow())
                .orElseThrow(() -> new NotFoundException("Nie znaleziono targów o nazwie " + rekord.nazwaTargow()));

        if (!targi.getBiuro().getId().equals(biuro.getId())) {
            throw new BusinessRuleException("Targi muszą należeć do tego samego biura targów co umowa");
        }

        Umowa kandydat = new Umowa(rekord.numer(), rekord.dataZawarcia(), klient, biuro, targi);
        CsvPola.waliduj(validator, kandydat);

        Optional<Umowa> istniejaca = umowaRepository.findByNumer(rekord.numer());
        if (istniejaca.isPresent()) {
            Umowa encja = istniejaca.get();
            encja.setDataZawarcia(rekord.dataZawarcia());
            encja.setKlient(klient);
            encja.setBiuro(biuro);
            encja.setTargi(targi);
            return false;
        }
        umowaRepository.save(kandydat);
        return true;
    }
}
