package pl.agh.edu.targi.zamowienie;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.agh.edu.targi.auth.KontekstUzytkownika;
import pl.agh.edu.targi.auth.RolaUzytkownika;
import pl.agh.edu.targi.auth.UprawnieniaService;
import pl.agh.edu.targi.cennik.TypStoiska;
import pl.agh.edu.targi.common.BusinessRuleException;
import pl.agh.edu.targi.common.NotFoundException;
import pl.agh.edu.targi.firma.DostawcaUslug;
import pl.agh.edu.targi.firma.DostawcaUslugRepository;
import pl.agh.edu.targi.naleznosc.Naleznosc;
import pl.agh.edu.targi.naleznosc.NaleznoscRepository;
import pl.agh.edu.targi.naleznosc.StatusNaleznosci;
import pl.agh.edu.targi.umowa.Umowa;
import pl.agh.edu.targi.umowa.UmowaRepository;
import pl.agh.edu.targi.usluga.PozycjaCennikaUslug;
import pl.agh.edu.targi.usluga.PozycjaCennikaUslugRepository;

@Service
public class ZamowienieUslugiService {

    private static final int DNI_TERMINU_PLATNOSCI = 14;
    private static final int SKALA_ILOSCI = 2;

    private final ZamowienieUslugiRepository zamowienieUslugiRepository;
    private final ZamowienieStoiskaRepository zamowienieStoiskaRepository;
    private final ZamowienieRepository zamowienieRepository;
    private final UmowaRepository umowaRepository;
    private final PozycjaCennikaUslugRepository pozycjaCennikaUslugRepository;
    private final DostawcaUslugRepository dostawcaUslugRepository;
    private final NaleznoscRepository naleznoscRepository;
    private final NumerZamowieniaGenerator numerGenerator;
    private final UprawnieniaService uprawnieniaService;

    public ZamowienieUslugiService(
            ZamowienieUslugiRepository zamowienieUslugiRepository,
            ZamowienieStoiskaRepository zamowienieStoiskaRepository,
            ZamowienieRepository zamowienieRepository,
            UmowaRepository umowaRepository,
            PozycjaCennikaUslugRepository pozycjaCennikaUslugRepository,
            DostawcaUslugRepository dostawcaUslugRepository,
            NaleznoscRepository naleznoscRepository,
            NumerZamowieniaGenerator numerGenerator,
            UprawnieniaService uprawnieniaService) {
        this.zamowienieUslugiRepository = zamowienieUslugiRepository;
        this.zamowienieStoiskaRepository = zamowienieStoiskaRepository;
        this.zamowienieRepository = zamowienieRepository;
        this.umowaRepository = umowaRepository;
        this.pozycjaCennikaUslugRepository = pozycjaCennikaUslugRepository;
        this.dostawcaUslugRepository = dostawcaUslugRepository;
        this.naleznoscRepository = naleznoscRepository;
        this.numerGenerator = numerGenerator;
        this.uprawnieniaService = uprawnieniaService;
    }

    @Transactional(readOnly = true)
    public List<ZamowienieUslugiResponse> findAll(Long umowaId) {
        KontekstUzytkownika kontekst = uprawnieniaService.aktualny();
        List<ZamowienieUslugi> zamowienia;
        if (kontekst.rola() == RolaUzytkownika.DOSTAWCA) {
            zamowienia = zamowienieUslugiRepository.findByWykonawcaId(kontekst.dostawcaId()).stream()
                    .filter(zamowienie -> umowaId == null
                            || Objects.equals(zamowienie.getUmowa().getId(), umowaId))
                    .toList();
        } else if (umowaId != null) {
            zamowienia = zamowienieUslugiRepository.findByUmowaId(umowaId);
        } else {
            zamowienia = zamowienieUslugiRepository.findAll(Sort.by("id"));
        }
        return zamowienia.stream()
                .sorted(Comparator.comparing(ZamowienieUslugi::getId,
                        Comparator.nullsLast(Comparator.naturalOrder())))
                .map(ZamowienieUslugiResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public ZamowienieUslugiResponse findById(Long id) {
        ZamowienieUslugi zamowienie = pobierzZamowienie(id);
        uprawnieniaService.wymagajOdczytuZamowienia(zamowienie.getWykonawca().getId());
        return ZamowienieUslugiResponse.from(zamowienie);
    }

    @Transactional
    public ZamowienieUslugiResponse create(ZamowienieUslugiRequest request) {
        uprawnieniaService.wymagajBiura();
        DaneZamowienia dane = zweryfikuj(request);
        String numer = numerGenerator.nastepnyNumer(request.dataZlozenia());
        return zapisz(numer, request.dataZlozenia(), dane);
    }

    @Transactional
    public ZamowienieUslugiResponse createWithNumer(String numer, ZamowienieUslugiRequest request) {
        uprawnieniaService.wymagajBiura();
        if (zamowienieRepository.findByNumer(numer).isPresent()) {
            throw new BusinessRuleException("Zamówienie o numerze " + numer + " już istnieje");
        }
        DaneZamowienia dane = zweryfikuj(request);
        return zapisz(numer, request.dataZlozenia(), dane);
    }

    @Transactional
    public ZamowienieUslugiResponse update(Long id, ZamowienieUslugiRequest request) {
        uprawnieniaService.wymagajBiura();
        ZamowienieUslugi zamowienie = pobierzZamowienie(id);
        Naleznosc naleznosc = naleznoscRepository.findByZamowienieId(id).orElse(null);
        if (naleznosc != null && naleznosc.getStatus() == StatusNaleznosci.OPLACONA) {
            throw new BusinessRuleException("Nie można zmienić zamówienia z opłaconą należnością");
        }

        DaneZamowienia dane = zweryfikuj(request);

        zamowienie.setDataZlozenia(request.dataZlozenia());
        zamowienie.setUmowa(dane.umowa());
        zamowienie.setPozycjaCennikaUslug(dane.pozycja());
        zamowienie.setIlosc(dane.ilosc());
        zamowienie.setWykonawca(dane.wykonawca());
        zamowienie.setSzczegoly(dane.szczegoly());

        if (naleznosc != null) {
            naleznosc.setKwota(zamowienie.obliczKwote());
        }

        return ZamowienieUslugiResponse.from(zamowienie);
    }

    @Transactional
    public void delete(Long id) {
        uprawnieniaService.wymagajBiura();
        ZamowienieUslugi zamowienie = pobierzZamowienie(id);
        Naleznosc naleznosc = naleznoscRepository.findByZamowienieId(id).orElse(null);
        if (naleznosc != null) {
            if (naleznosc.getStatus() == StatusNaleznosci.OPLACONA) {
                throw new BusinessRuleException("Nie można usunąć zamówienia z opłaconą należnością");
            }
            naleznoscRepository.delete(naleznosc);
        }
        zamowienieUslugiRepository.delete(zamowienie);
    }

    private ZamowienieUslugiResponse zapisz(String numer, LocalDate dataZlozenia, DaneZamowienia dane) {
        ZamowienieUslugi zamowienie = zamowienieUslugiRepository.save(
                new ZamowienieUslugi(numer, dataZlozenia, dane.umowa(), dane.pozycja(), dane.ilosc(),
                        dane.wykonawca(), dane.szczegoly()));

        LocalDate terminPlatnosci = dataZlozenia.plusDays(DNI_TERMINU_PLATNOSCI);
        Naleznosc naleznosc = new Naleznosc(zamowienie, zamowienie.obliczKwote(), terminPlatnosci,
                StatusNaleznosci.NIEOPLACONA);
        naleznoscRepository.save(naleznosc);

        return ZamowienieUslugiResponse.from(zamowienie);
    }

    private DaneZamowienia zweryfikuj(ZamowienieUslugiRequest request) {
        Umowa umowa = pobierzUmowe(request.umowaId());
        PozycjaCennikaUslug pozycja = pobierzPozycjeCennika(request.pozycjaCennikaUslugId());
        DostawcaUslug wykonawca = pobierzWykonawce(request.wykonawcaId());

        if (!zamowienieStoiskaRepository.existsByUmowaId(request.umowaId())) {
            throw new BusinessRuleException(
                    "Aby zamówić usługę dodatkową, umowa musi zawierać zamówienie stoiska");
        }
        if (pozycja.isWymagaZabudowyOrganizatora()
                && !zamowienieStoiskaRepository.existsByUmowaIdAndPozycjaCennikaTypStoiska(
                        request.umowaId(), TypStoiska.STOISKO_ZABUDOWANE_PRZEZ_ORGANIZATORA)) {
            throw new BusinessRuleException("Usługa " + pozycja.getNazwa()
                    + " wymaga w umowie stoiska zabudowanego przez organizatora");
        }
        if (wykonawca.getRodzajUslugi() != pozycja.getRodzajUslugi()) {
            throw new BusinessRuleException(
                    "Wykonawca usługi " + pozycja.getNazwa() + " musi świadczyć usługę typu "
                            + pozycja.getRodzajUslugi());
        }

        BigDecimal ilosc = request.ilosc();
        if (pozycja.getJednostka().czyWymagaCalkowitej() && ilosc.stripTrailingZeros().scale() > 0) {
            throw new BusinessRuleException(
                    "Ilość dla jednostki " + pozycja.getJednostka() + " musi być liczbą całkowitą");
        }
        ilosc = ilosc.setScale(SKALA_ILOSCI, RoundingMode.HALF_UP);
        if (ilosc.signum() <= 0) {
            throw new BusinessRuleException(
                    "Ilość po zaokrągleniu do dwóch miejsc po przecinku musi być większa od 0");
        }

        String szczegoly = request.szczegoly() == null || request.szczegoly().isBlank()
                ? null
                : request.szczegoly().strip();
        if (pozycja.isWymagaSzczegolow() && szczegoly == null) {
            String podpowiedz = pozycja.getOpisWymaganychSzczegolow();
            throw new BusinessRuleException("Dla usługi " + pozycja.getNazwa() + " wymagane są szczegóły"
                    + (podpowiedz == null || podpowiedz.isBlank() ? "" : ": " + podpowiedz));
        }

        return new DaneZamowienia(umowa, pozycja, wykonawca, ilosc, szczegoly);
    }

    private ZamowienieUslugi pobierzZamowienie(Long id) {
        return zamowienieUslugiRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Zamówienie usługi", id));
    }

    private Umowa pobierzUmowe(Long umowaId) {
        return umowaRepository.findById(umowaId)
                .orElseThrow(() -> new NotFoundException("Umowa", umowaId));
    }

    private PozycjaCennikaUslug pobierzPozycjeCennika(Long pozycjaId) {
        return pozycjaCennikaUslugRepository.findById(pozycjaId)
                .orElseThrow(() -> new NotFoundException("Pozycja cennika usług", pozycjaId));
    }

    private DostawcaUslug pobierzWykonawce(Long wykonawcaId) {
        return dostawcaUslugRepository.findById(wykonawcaId)
                .orElseThrow(() -> new NotFoundException("Dostawca usług", wykonawcaId));
    }

    private record DaneZamowienia(Umowa umowa, PozycjaCennikaUslug pozycja, DostawcaUslug wykonawca,
            BigDecimal ilosc, String szczegoly) {
    }
}
