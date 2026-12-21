package pl.agh.edu.targi.csv;

import jakarta.validation.Validator;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import org.apache.commons.csv.CSVRecord;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Component;
import pl.agh.edu.targi.cennik.PozycjaCennika;
import pl.agh.edu.targi.cennik.PozycjaCennikaRepository;
import pl.agh.edu.targi.cennik.Strefa;
import pl.agh.edu.targi.cennik.TypStoiska;
import pl.agh.edu.targi.common.BusinessRuleException;
import pl.agh.edu.targi.common.NotFoundException;
import pl.agh.edu.targi.firma.DostawcaUslug;
import pl.agh.edu.targi.firma.DostawcaUslugRepository;
import pl.agh.edu.targi.umowa.Umowa;
import pl.agh.edu.targi.umowa.UmowaRepository;
import pl.agh.edu.targi.zamowienie.Zamowienie;
import pl.agh.edu.targi.zamowienie.ZamowienieRepository;
import pl.agh.edu.targi.zamowienie.ZamowienieStoiska;
import pl.agh.edu.targi.zamowienie.ZamowienieStoiskaRepository;
import pl.agh.edu.targi.zamowienie.ZamowienieStoiskaRequest;
import pl.agh.edu.targi.zamowienie.ZamowienieStoiskaService;

@Component
public class ZamowienieStoiskaCsvMapper implements CsvZbior<ZamowienieStoiskaCsvMapper.ZamowienieStoiskaCsv> {

    public record ZamowienieStoiskaCsv(
            String numer,
            LocalDate dataZlozenia,
            String numerUmowy,
            TypStoiska typStoiska,
            Strefa strefa,
            BigDecimal powierzchniaM2,
            String nipWykonawcy) {
    }

    private static final String[] NAGLOWKI = {
            "numer", "dataZlozenia", "numerUmowy", "typStoiska", "strefa", "powierzchniaM2", "nipWykonawcy"
    };

    private final ZamowienieStoiskaRepository stoiskaRepository;
    private final ZamowienieRepository zamowienieRepository;
    private final UmowaRepository umowaRepository;
    private final PozycjaCennikaRepository cennikRepository;
    private final DostawcaUslugRepository dostawcaRepository;
    private final ZamowienieStoiskaService stoiskaService;
    private final Validator validator;

    public ZamowienieStoiskaCsvMapper(
            ZamowienieStoiskaRepository stoiskaRepository,
            ZamowienieRepository zamowienieRepository,
            UmowaRepository umowaRepository,
            PozycjaCennikaRepository cennikRepository,
            DostawcaUslugRepository dostawcaRepository,
            ZamowienieStoiskaService stoiskaService,
            Validator validator) {
        this.stoiskaRepository = stoiskaRepository;
        this.zamowienieRepository = zamowienieRepository;
        this.umowaRepository = umowaRepository;
        this.cennikRepository = cennikRepository;
        this.dostawcaRepository = dostawcaRepository;
        this.stoiskaService = stoiskaService;
        this.validator = validator;
    }

    @Override
    public String nazwaZbioru() {
        return "zamowienia-stoisk";
    }

    @Override
    public int kolejnoscImportu() {
        return 7;
    }

    @Override
    public String[] naglowki() {
        return NAGLOWKI.clone();
    }

    @Override
    public String[] doWiersza(ZamowienieStoiskaCsv obiekt) {
        return new String[]{
                obiekt.numer(),
                obiekt.dataZlozenia().toString(),
                obiekt.numerUmowy(),
                obiekt.typStoiska().name(),
                obiekt.strefa().name(),
                CsvPola.kwotaDoTekstu(obiekt.powierzchniaM2()),
                CsvPola.pustyJesliNull(obiekt.nipWykonawcy())
        };
    }

    @Override
    public ZamowienieStoiskaCsv zWiersza(CSVRecord wiersz) {
        return new ZamowienieStoiskaCsv(
                CsvPola.wymagane(wiersz, "numer"),
                CsvPola.wymaganaData(wiersz, "dataZlozenia"),
                CsvPola.wymagane(wiersz, "numerUmowy"),
                CsvPola.wymaganyEnum(wiersz, "typStoiska", TypStoiska.class),
                CsvPola.wymaganyEnum(wiersz, "strefa", Strefa.class),
                CsvPola.wymaganaKwota(wiersz, "powierzchniaM2"),
                CsvPola.opcjonalne(wiersz, "nipWykonawcy"));
    }

    @Override
    public List<ZamowienieStoiskaCsv> pobierzDoEksportu() {
        return stoiskaRepository.findAll(Sort.by("id")).stream()
                .map(z -> new ZamowienieStoiskaCsv(
                        z.getNumer(),
                        z.getDataZlozenia(),
                        z.getUmowa().getNumer(),
                        z.getPozycjaCennika().getTypStoiska(),
                        z.getPozycjaCennika().getStrefa(),
                        z.getPowierzchniaM2(),
                        z.getWykonawca() != null ? z.getWykonawca().getNip() : null))
                .toList();
    }

    @Override
    public boolean zapiszLubAktualizuj(ZamowienieStoiskaCsv rekord) {
        Umowa umowa = umowaRepository.findByNumer(rekord.numerUmowy())
                .orElseThrow(() -> new NotFoundException("Nie znaleziono umowy o numerze " + rekord.numerUmowy()));
        PozycjaCennika pozycja = cennikRepository.findByTypStoiskaAndStrefa(rekord.typStoiska(), rekord.strefa())
                .orElseThrow(() -> new NotFoundException(
                        "Nie znaleziono pozycji cennika dla " + rekord.typStoiska() + " i " + rekord.strefa()));
        DostawcaUslug wykonawca = null;
        if (rekord.nipWykonawcy() != null) {
            wykonawca = dostawcaRepository.findByNip(rekord.nipWykonawcy())
                    .orElseThrow(() -> new NotFoundException(
                            "Nie znaleziono dostawcy usług o NIP " + rekord.nipWykonawcy()));
        }

        ZamowienieStoiskaRequest request = new ZamowienieStoiskaRequest(
                rekord.dataZlozenia(),
                umowa.getId(),
                rekord.powierzchniaM2(),
                pozycja.getId(),
                wykonawca != null ? wykonawca.getId() : null);
        CsvPola.waliduj(validator, request);

        Optional<Zamowienie> istniejace = zamowienieRepository.findByNumer(rekord.numer());
        if (istniejace.isPresent()) {
            if (!(istniejace.get() instanceof ZamowienieStoiska istniejaceStoisko)) {
                throw new BusinessRuleException("Zamówienie " + rekord.numer() + " nie jest zamówieniem stoiska");
            }
            if (!czyBezZmian(istniejaceStoisko, rekord.dataZlozenia(), umowa, rekord.powierzchniaM2(), pozycja,
                    wykonawca)) {
                stoiskaService.update(istniejaceStoisko.getId(), request);
            }
            return false;
        }
        stoiskaService.createWithNumer(rekord.numer(), request);
        return true;
    }

    private boolean czyBezZmian(ZamowienieStoiska istniejace, LocalDate dataZlozenia, Umowa umowa,
            BigDecimal powierzchniaM2, PozycjaCennika pozycja, DostawcaUslug wykonawca) {
        Long istniejacyWykonawcaId = istniejace.getWykonawca() != null ? istniejace.getWykonawca().getId() : null;
        Long nowyWykonawcaId = wykonawca != null ? wykonawca.getId() : null;
        return Objects.equals(istniejace.getDataZlozenia(), dataZlozenia)
                && Objects.equals(istniejace.getUmowa().getId(), umowa.getId())
                && istniejace.getPowierzchniaM2().compareTo(powierzchniaM2) == 0
                && Objects.equals(istniejace.getPozycjaCennika().getId(), pozycja.getId())
                && Objects.equals(istniejacyWykonawcaId, nowyWykonawcaId);
    }
}
