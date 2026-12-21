package pl.agh.edu.targi.zamowienie;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.agh.edu.targi.auth.KontekstUzytkownika;
import pl.agh.edu.targi.auth.RolaUzytkownika;
import pl.agh.edu.targi.auth.UprawnieniaService;
import pl.agh.edu.targi.cennik.PozycjaCennika;
import pl.agh.edu.targi.cennik.PozycjaCennikaRepository;
import pl.agh.edu.targi.cennik.TypStoiska;
import pl.agh.edu.targi.common.BusinessRuleException;
import pl.agh.edu.targi.common.NotFoundException;
import pl.agh.edu.targi.firma.DostawcaUslug;
import pl.agh.edu.targi.firma.DostawcaUslugRepository;
import pl.agh.edu.targi.firma.RodzajUslugi;
import pl.agh.edu.targi.naleznosc.Naleznosc;
import pl.agh.edu.targi.naleznosc.NaleznoscRepository;
import pl.agh.edu.targi.naleznosc.StatusNaleznosci;
import pl.agh.edu.targi.umowa.Umowa;
import pl.agh.edu.targi.umowa.UmowaRepository;

@Service
public class ZamowienieStoiskaService {

    private static final int DNI_TERMINU_PLATNOSCI = 14;

    private final ZamowienieStoiskaRepository zamowienieStoiskaRepository;
    private final ZamowienieRepository zamowienieRepository;
    private final UmowaRepository umowaRepository;
    private final PozycjaCennikaRepository pozycjaCennikaRepository;
    private final DostawcaUslugRepository dostawcaUslugRepository;
    private final NaleznoscRepository naleznoscRepository;
    private final NumerZamowieniaGenerator numerGenerator;
    private final UprawnieniaService uprawnieniaService;

    public ZamowienieStoiskaService(
            ZamowienieStoiskaRepository zamowienieStoiskaRepository,
            ZamowienieRepository zamowienieRepository,
            UmowaRepository umowaRepository,
            PozycjaCennikaRepository pozycjaCennikaRepository,
            DostawcaUslugRepository dostawcaUslugRepository,
            NaleznoscRepository naleznoscRepository,
            NumerZamowieniaGenerator numerGenerator,
            UprawnieniaService uprawnieniaService) {
        this.zamowienieStoiskaRepository = zamowienieStoiskaRepository;
        this.zamowienieRepository = zamowienieRepository;
        this.umowaRepository = umowaRepository;
        this.pozycjaCennikaRepository = pozycjaCennikaRepository;
        this.dostawcaUslugRepository = dostawcaUslugRepository;
        this.naleznoscRepository = naleznoscRepository;
        this.numerGenerator = numerGenerator;
        this.uprawnieniaService = uprawnieniaService;
    }

    @Transactional(readOnly = true)
    public List<ZamowienieStoiskaResponse> findAll() {
        KontekstUzytkownika kontekst = uprawnieniaService.aktualny();
        List<ZamowienieStoiska> zamowienia = kontekst.rola() == RolaUzytkownika.DOSTAWCA
                ? zamowienieStoiskaRepository.findByWykonawcaId(kontekst.dostawcaId()).stream()
                        .sorted(Comparator.comparing(ZamowienieStoiska::getId,
                                Comparator.nullsLast(Comparator.naturalOrder())))
                        .toList()
                : zamowienieStoiskaRepository.findAll(Sort.by("id"));
        return zamowienia.stream()
                .map(ZamowienieStoiskaResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public ZamowienieStoiskaResponse findById(Long id) {
        ZamowienieStoiska zamowienie = pobierzZamowienie(id);
        Long wykonawcaId = zamowienie.getWykonawca() != null ? zamowienie.getWykonawca().getId() : null;
        uprawnieniaService.wymagajOdczytuZamowienia(wykonawcaId);
        return ZamowienieStoiskaResponse.from(zamowienie);
    }

    @Transactional
    public ZamowienieStoiskaResponse create(ZamowienieStoiskaRequest request) {
        uprawnieniaService.wymagajBiura();
        String numer = numerGenerator.nastepnyNumer(request.dataZlozenia());
        return utworzZNumerem(numer, request);
    }

    @Transactional
    public ZamowienieStoiskaResponse createWithNumer(String numer, ZamowienieStoiskaRequest request) {
        uprawnieniaService.wymagajBiura();
        if (zamowienieRepository.findByNumer(numer).isPresent()) {
            throw new BusinessRuleException("Zamówienie o numerze " + numer + " już istnieje");
        }
        return utworzZNumerem(numer, request);
    }

    @Transactional
    public ZamowienieStoiskaResponse update(Long id, ZamowienieStoiskaRequest request) {
        uprawnieniaService.wymagajBiura();
        ZamowienieStoiska zamowienie = pobierzZamowienie(id);
        Naleznosc naleznosc = naleznoscRepository.findByZamowienieId(id).orElse(null);
        if (naleznosc != null && naleznosc.getStatus() == StatusNaleznosci.OPLACONA) {
            throw new BusinessRuleException("Nie można zmienić zamówienia z opłaconą należnością");
        }

        Umowa umowa = pobierzUmowe(request.umowaId());
        PozycjaCennika pozycja = pobierzPozycjeCennika(request.pozycjaCennikaId());
        DostawcaUslug wykonawca = zweryfikujWykonawce(pozycja.getTypStoiska(), request.wykonawcaId());

        zamowienie.setDataZlozenia(request.dataZlozenia());
        zamowienie.setUmowa(umowa);
        zamowienie.setPowierzchniaM2(request.powierzchniaM2());
        zamowienie.setPozycjaCennika(pozycja);
        zamowienie.setWykonawca(wykonawca);

        if (naleznosc != null) {
            naleznosc.setKwota(zamowienie.obliczKwote());
        }

        return ZamowienieStoiskaResponse.from(zamowienie);
    }

    @Transactional
    public void delete(Long id) {
        uprawnieniaService.wymagajBiura();
        ZamowienieStoiska zamowienie = pobierzZamowienie(id);
        Naleznosc naleznosc = naleznoscRepository.findByZamowienieId(id).orElse(null);
        if (naleznosc != null) {
            if (naleznosc.getStatus() == StatusNaleznosci.OPLACONA) {
                throw new BusinessRuleException("Nie można usunąć zamówienia z opłaconą należnością");
            }
            naleznoscRepository.delete(naleznosc);
        }
        zamowienieStoiskaRepository.delete(zamowienie);
    }

    private ZamowienieStoiskaResponse utworzZNumerem(String numer, ZamowienieStoiskaRequest request) {
        Umowa umowa = pobierzUmowe(request.umowaId());
        PozycjaCennika pozycja = pobierzPozycjeCennika(request.pozycjaCennikaId());
        DostawcaUslug wykonawca = zweryfikujWykonawce(pozycja.getTypStoiska(), request.wykonawcaId());

        ZamowienieStoiska zamowienie = zamowienieStoiskaRepository.save(
                new ZamowienieStoiska(numer, request.dataZlozenia(), umowa, request.powierzchniaM2(), pozycja,
                        wykonawca));

        LocalDate terminPlatnosci = request.dataZlozenia().plusDays(DNI_TERMINU_PLATNOSCI);
        Naleznosc naleznosc = new Naleznosc(zamowienie, zamowienie.obliczKwote(), terminPlatnosci,
                StatusNaleznosci.NIEOPLACONA);
        naleznoscRepository.save(naleznosc);

        return ZamowienieStoiskaResponse.from(zamowienie);
    }

    private ZamowienieStoiska pobierzZamowienie(Long id) {
        return zamowienieStoiskaRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Zamówienie stoiska", id));
    }

    private Umowa pobierzUmowe(Long umowaId) {
        return umowaRepository.findById(umowaId)
                .orElseThrow(() -> new NotFoundException("Umowa", umowaId));
    }

    private PozycjaCennika pobierzPozycjeCennika(Long pozycjaCennikaId) {
        return pozycjaCennikaRepository.findById(pozycjaCennikaId)
                .orElseThrow(() -> new NotFoundException("Pozycja cennika", pozycjaCennikaId));
    }

    private DostawcaUslug zweryfikujWykonawce(TypStoiska typStoiska, Long wykonawcaId) {
        if (typStoiska == TypStoiska.STOISKO_ZABUDOWANE_PRZEZ_ORGANIZATORA) {
            if (wykonawcaId == null) {
                throw new BusinessRuleException(
                        "Stoisko zabudowane przez organizatora wymaga wskazania wykonawcy zabudowy");
            }
            DostawcaUslug wykonawca = dostawcaUslugRepository.findById(wykonawcaId)
                    .orElseThrow(() -> new NotFoundException("Dostawca usług", wykonawcaId));
            if (wykonawca.getRodzajUslugi() != RodzajUslugi.ZABUDOWA) {
                throw new BusinessRuleException(
                        "Wykonawca stoiska zabudowanego musi świadczyć usługę typu ZABUDOWA");
            }
            return wykonawca;
        }
        if (wykonawcaId != null) {
            throw new BusinessRuleException(
                    "Powierzchnia pod własną zabudowę nie może mieć przypisanego wykonawcy");
        }
        return null;
    }
}
