package pl.agh.edu.targi.zamowienie;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.agh.edu.targi.auth.RolaUzytkownika;
import pl.agh.edu.targi.auth.UprawnieniaService;
import pl.agh.edu.targi.firma.DostawcaUslug;
import pl.agh.edu.targi.firma.RodzajUslugi;
import pl.agh.edu.targi.naleznosc.Naleznosc;
import pl.agh.edu.targi.naleznosc.NaleznoscRepository;
import pl.agh.edu.targi.naleznosc.StatusNaleznosci;

@Service
public class ZamowienieZbiorczeService {

    private static final String TYP_STOISKO = "STOISKO";
    private static final String TYP_USLUGA = "USLUGA";

    private final ZamowienieRepository zamowienieRepository;
    private final NaleznoscRepository naleznoscRepository;
    private final UprawnieniaService uprawnieniaService;

    public ZamowienieZbiorczeService(ZamowienieRepository zamowienieRepository,
            NaleznoscRepository naleznoscRepository, UprawnieniaService uprawnieniaService) {
        this.zamowienieRepository = zamowienieRepository;
        this.naleznoscRepository = naleznoscRepository;
        this.uprawnieniaService = uprawnieniaService;
    }

    @Transactional(readOnly = true)
    public List<ZamowienieZbiorczeResponse> findAll(Long umowaId) {
        boolean pokazujNaleznosci = uprawnieniaService.aktualny().rola() != RolaUzytkownika.DOSTAWCA;
        List<Zamowienie> zamowienia = umowaId != null
                ? zamowienieRepository.findByUmowaId(umowaId)
                : zamowienieRepository.findAll(Sort.by("id"));
        Map<Long, StatusNaleznosci> statusy = pokazujNaleznosci ? pobierzStatusy() : Map.of();

        return zamowienia.stream()
                .filter(zamowienie -> uprawnieniaService.czyWidziZamowienie(idWykonawcy(zamowienie)))
                .sorted(Comparator.comparing(Zamowienie::getId, Comparator.nullsLast(Comparator.naturalOrder())))
                .map(zamowienie -> mapuj(zamowienie, statusy.get(zamowienie.getId())))
                .toList();
    }

    private Map<Long, StatusNaleznosci> pobierzStatusy() {
        return naleznoscRepository.findAll().stream()
                .collect(Collectors.toMap(naleznosc -> naleznosc.getZamowienie().getId(), Naleznosc::getStatus,
                        (pierwszy, drugi) -> pierwszy));
    }

    private Long idWykonawcy(Zamowienie zamowienie) {
        DostawcaUslug wykonawca = wykonawca(zamowienie);
        return wykonawca != null ? wykonawca.getId() : null;
    }

    private DostawcaUslug wykonawca(Zamowienie zamowienie) {
        if (zamowienie instanceof ZamowienieStoiska stoisko) {
            return stoisko.getWykonawca();
        }
        if (zamowienie instanceof ZamowienieUslugi uslugi) {
            return uslugi.getWykonawca();
        }
        return null;
    }

    private ZamowienieZbiorczeResponse mapuj(Zamowienie zamowienie, StatusNaleznosci status) {
        DostawcaUslug wykonawca = wykonawca(zamowienie);
        String nazwaKlienta = zamowienie.getUmowa().getKlient().getNazwa();

        if (zamowienie instanceof ZamowienieStoiska stoisko) {
            String opis = "Stoisko " + stoisko.getPozycjaCennika().getTypStoiska() + ", "
                    + stoisko.getPozycjaCennika().getStrefa() + ", "
                    + stoisko.getPowierzchniaM2().stripTrailingZeros().toPlainString() + " m2";
            return odpowiedz(zamowienie, TYP_STOISKO, nazwaKlienta, opis, wykonawca, null, status);
        }
        if (zamowienie instanceof ZamowienieUslugi uslugi) {
            String opis = uslugi.getPozycjaCennikaUslug().getNazwa() + ", "
                    + uslugi.getIlosc().stripTrailingZeros().toPlainString() + " "
                    + uslugi.getPozycjaCennikaUslug().getJednostka();
            return odpowiedz(zamowienie, TYP_USLUGA, nazwaKlienta, opis, wykonawca,
                    uslugi.getPozycjaCennikaUslug().getRodzajUslugi(), status);
        }
        throw new IllegalStateException(
                "Nieobsługiwany typ zamówienia: " + zamowienie.getClass().getSimpleName());
    }

    private ZamowienieZbiorczeResponse odpowiedz(Zamowienie zamowienie, String typ, String nazwaKlienta,
            String opis, DostawcaUslug wykonawca, RodzajUslugi rodzajUslugi,
            StatusNaleznosci status) {
        return new ZamowienieZbiorczeResponse(
                zamowienie.getId(),
                zamowienie.getNumer(),
                typ,
                zamowienie.getDataZlozenia(),
                zamowienie.getUmowa().getId(),
                zamowienie.getUmowa().getNumer(),
                nazwaKlienta,
                opis,
                wykonawca != null ? wykonawca.getId() : null,
                wykonawca != null ? wykonawca.getNazwa() : null,
                rodzajUslugi,
                zamowienie.obliczKwote(),
                status);
    }
}
