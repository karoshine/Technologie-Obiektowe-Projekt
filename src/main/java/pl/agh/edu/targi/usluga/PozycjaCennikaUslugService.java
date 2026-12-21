package pl.agh.edu.targi.usluga;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.agh.edu.targi.auth.UprawnieniaService;
import pl.agh.edu.targi.common.BusinessRuleException;
import pl.agh.edu.targi.common.NotFoundException;
import pl.agh.edu.targi.firma.RodzajUslugi;
import pl.agh.edu.targi.zamowienie.ZamowienieUslugiRepository;

@Service
public class PozycjaCennikaUslugService {

    private final PozycjaCennikaUslugRepository repository;
    private final ZamowienieUslugiRepository zamowienieUslugiRepository;
    private final UprawnieniaService uprawnieniaService;

    public PozycjaCennikaUslugService(
            PozycjaCennikaUslugRepository repository,
            ZamowienieUslugiRepository zamowienieUslugiRepository,
            UprawnieniaService uprawnieniaService) {
        this.repository = repository;
        this.zamowienieUslugiRepository = zamowienieUslugiRepository;
        this.uprawnieniaService = uprawnieniaService;
    }

    @Transactional(readOnly = true)
    public List<PozycjaCennikaUslugResponse> findAll(RodzajUslugi rodzajUslugi, Boolean wymagaZabudowy) {
        return pobierzDoFiltrowania(rodzajUslugi, wymagaZabudowy).stream()
                .filter(pozycja -> rodzajUslugi == null || pozycja.getRodzajUslugi() == rodzajUslugi)
                .filter(pozycja -> wymagaZabudowy == null
                        || pozycja.isWymagaZabudowyOrganizatora() == wymagaZabudowy)
                .sorted(Comparator.comparing(PozycjaCennikaUslug::getId))
                .map(PozycjaCennikaUslugResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public PozycjaCennikaUslugResponse findById(Long id) {
        return PozycjaCennikaUslugResponse.from(pobierz(id));
    }

    @Transactional
    public PozycjaCennikaUslugResponse create(PozycjaCennikaUslugRequest request) {
        uprawnieniaService.wymagajBiura();
        if (repository.findByKod(request.kod()).isPresent()) {
            throw kodZajety(request.kod());
        }
        PozycjaCennikaUslug zapisana = repository.save(new PozycjaCennikaUslug(
                request.kod(),
                request.nazwa(),
                request.rodzajUslugi(),
                request.jednostka(),
                normalizujCene(request.cenaJednostkowa()),
                request.wymagaZabudowyOrganizatora(),
                request.wymagaSzczegolow(),
                request.opisWymaganychSzczegolow()));
        return PozycjaCennikaUslugResponse.from(zapisana);
    }

    @Transactional
    public PozycjaCennikaUslugResponse update(Long id, PozycjaCennikaUslugRequest request) {
        uprawnieniaService.wymagajBiura();
        PozycjaCennikaUslug pozycja = pobierz(id);
        Optional<PozycjaCennikaUslug> istniejaca = repository.findByKod(request.kod());
        if (istniejaca.isPresent() && !istniejaca.get().getId().equals(id)) {
            throw kodZajety(request.kod());
        }
        pozycja.setKod(request.kod());
        pozycja.setNazwa(request.nazwa());
        pozycja.setRodzajUslugi(request.rodzajUslugi());
        pozycja.setJednostka(request.jednostka());
        pozycja.setCenaJednostkowa(normalizujCene(request.cenaJednostkowa()));
        pozycja.setWymagaZabudowyOrganizatora(request.wymagaZabudowyOrganizatora());
        pozycja.setWymagaSzczegolow(request.wymagaSzczegolow());
        pozycja.setOpisWymaganychSzczegolow(request.opisWymaganychSzczegolow());
        return PozycjaCennikaUslugResponse.from(pozycja);
    }

    @Transactional
    public void delete(Long id) {
        uprawnieniaService.wymagajBiura();
        PozycjaCennikaUslug pozycja = pobierz(id);
        if (zamowienieUslugiRepository.existsByPozycjaCennikaUslugId(id)) {
            throw new BusinessRuleException(
                    "Nie można usunąć pozycji cennika usług użytej w zamówieniu usługi dodatkowej");
        }
        repository.delete(pozycja);
    }

    private List<PozycjaCennikaUslug> pobierzDoFiltrowania(RodzajUslugi rodzajUslugi, Boolean wymagaZabudowy) {
        if (rodzajUslugi != null) {
            return repository.findByRodzajUslugi(rodzajUslugi);
        }
        if (wymagaZabudowy != null) {
            return repository.findByWymagaZabudowyOrganizatora(wymagaZabudowy);
        }
        return repository.findAll(Sort.by("id"));
    }

    private PozycjaCennikaUslug pobierz(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Pozycja cennika usług", id));
    }

    private BigDecimal normalizujCene(BigDecimal cena) {
        BigDecimal zaokraglona = cena.setScale(2, RoundingMode.HALF_UP);
        if (zaokraglona.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessRuleException("Cena jednostkowa musi być większa od 0");
        }
        return zaokraglona;
    }

    private BusinessRuleException kodZajety(String kod) {
        return new BusinessRuleException("Pozycja cennika usług o kodzie " + kod + " już istnieje");
    }
}