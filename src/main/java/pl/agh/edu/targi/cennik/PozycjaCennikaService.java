package pl.agh.edu.targi.cennik;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.agh.edu.targi.auth.UprawnieniaService;
import pl.agh.edu.targi.common.BusinessRuleException;
import pl.agh.edu.targi.common.NotFoundException;
import pl.agh.edu.targi.zamowienie.ZamowienieStoiskaRepository;

@Service
public class PozycjaCennikaService {

    private final PozycjaCennikaRepository repository;
    private final ZamowienieStoiskaRepository zamowienieStoiskaRepository;
    private final UprawnieniaService uprawnieniaService;

    public PozycjaCennikaService(
            PozycjaCennikaRepository repository,
            ZamowienieStoiskaRepository zamowienieStoiskaRepository,
            UprawnieniaService uprawnieniaService) {
        this.repository = repository;
        this.zamowienieStoiskaRepository = zamowienieStoiskaRepository;
        this.uprawnieniaService = uprawnieniaService;
    }

    @Transactional(readOnly = true)
    public List<PozycjaCennikaResponse> findAll() {
        return repository.findAll(Sort.by("id")).stream()
                .map(PozycjaCennikaResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public PozycjaCennikaResponse findById(Long id) {
        return PozycjaCennikaResponse.from(pobierz(id));
    }

    @Transactional
    public PozycjaCennikaResponse create(PozycjaCennikaRequest request) {
        uprawnieniaService.wymagajBiura();
        if (repository.findByTypStoiskaAndStrefa(request.typStoiska(), request.strefa()).isPresent()) {
            throw paraZajeta(request.typStoiska(), request.strefa());
        }
        BigDecimal cena = normalizujCene(request.cenaZaM2());
        PozycjaCennika zapisana = repository.save(new PozycjaCennika(request.typStoiska(), request.strefa(), cena));
        return PozycjaCennikaResponse.from(zapisana);
    }

    @Transactional
    public PozycjaCennikaResponse update(Long id, PozycjaCennikaRequest request) {
        uprawnieniaService.wymagajBiura();
        PozycjaCennika pozycja = pobierz(id);
        Optional<PozycjaCennika> istniejaca = repository.findByTypStoiskaAndStrefa(
                request.typStoiska(), request.strefa());
        if (istniejaca.isPresent() && !istniejaca.get().getId().equals(id)) {
            throw paraZajeta(request.typStoiska(), request.strefa());
        }
        pozycja.setTypStoiska(request.typStoiska());
        pozycja.setStrefa(request.strefa());
        pozycja.setCenaZaM2(normalizujCene(request.cenaZaM2()));
        return PozycjaCennikaResponse.from(pozycja);
    }

    @Transactional
    public void delete(Long id) {
        uprawnieniaService.wymagajBiura();
        PozycjaCennika pozycja = pobierz(id);
        if (zamowienieStoiskaRepository.existsByPozycjaCennikaId(id)) {
            throw new BusinessRuleException("Nie można usunąć pozycji cennika użytej w zamówieniu stoiska");
        }
        repository.delete(pozycja);
    }

    private PozycjaCennika pobierz(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new NotFoundException("Pozycja cennika", id));
    }

    private BigDecimal normalizujCene(BigDecimal cena) {
        BigDecimal zaokraglona = cena.setScale(2, RoundingMode.HALF_UP);
        if (zaokraglona.compareTo(BigDecimal.ZERO) <= 0) {
            throw new BusinessRuleException("Cena za m² musi być większa od 0");
        }
        return zaokraglona;
    }

    private BusinessRuleException paraZajeta(TypStoiska typStoiska, Strefa strefa) {
        return new BusinessRuleException(
                "Pozycja cennika dla pary (" + typStoiska + ", " + strefa + ") już istnieje");
    }
}
