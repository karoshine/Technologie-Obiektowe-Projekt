package pl.agh.edu.targi.targi;

import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.agh.edu.targi.auth.UprawnieniaService;
import pl.agh.edu.targi.common.BusinessRuleException;
import pl.agh.edu.targi.common.NotFoundException;
import pl.agh.edu.targi.firma.BiuroTargow;
import pl.agh.edu.targi.firma.BiuroTargowRepository;

@Service
public class TargiService {

    private final TargiRepository targiRepository;
    private final BiuroTargowRepository biuroRepository;
    private final UprawnieniaService uprawnieniaService;

    public TargiService(TargiRepository targiRepository, BiuroTargowRepository biuroRepository,
            UprawnieniaService uprawnieniaService) {
        this.targiRepository = targiRepository;
        this.biuroRepository = biuroRepository;
        this.uprawnieniaService = uprawnieniaService;
    }

    @Transactional(readOnly = true)
    public List<TargiResponse> findAll() {
        return targiRepository.findAll(Sort.by("id")).stream()
                .map(TargiResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public TargiResponse findById(Long id) {
        return TargiResponse.from(pobierz(id));
    }

    @Transactional
    public TargiResponse create(TargiRequest request) {
        uprawnieniaService.wymagajBiura();
        sprawdzDaty(request);
        if (targiRepository.findByNazwa(request.nazwa()).isPresent()) {
            throw nazwaZajeta(request.nazwa());
        }
        BiuroTargow biuro = pobierzBiuro(request.biuroId());
        Targi zapisane = targiRepository.save(new Targi(request.nazwa(), request.dataOd(), request.dataDo(), biuro));
        return TargiResponse.from(zapisane);
    }

    @Transactional
    public TargiResponse update(Long id, TargiRequest request) {
        uprawnieniaService.wymagajBiura();
        sprawdzDaty(request);
        Targi targi = pobierz(id);
        Optional<Targi> istniejace = targiRepository.findByNazwa(request.nazwa());
        if (istniejace.isPresent() && !istniejace.get().getId().equals(id)) {
            throw nazwaZajeta(request.nazwa());
        }
        BiuroTargow biuro = pobierzBiuro(request.biuroId());
        targi.setNazwa(request.nazwa());
        targi.setDataOd(request.dataOd());
        targi.setDataDo(request.dataDo());
        targi.setBiuro(biuro);
        return TargiResponse.from(targi);
    }

    @Transactional
    public void delete(Long id) {
        uprawnieniaService.wymagajBiura();
        Targi targi = pobierz(id);
        targiRepository.delete(targi);
    }

    private Targi pobierz(Long id) {
        return targiRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Targi", id));
    }

    private BiuroTargow pobierzBiuro(Long biuroId) {
        return biuroRepository.findById(biuroId)
                .orElseThrow(() -> new NotFoundException("Biuro targów", biuroId));
    }

    private void sprawdzDaty(TargiRequest request) {
        if (request.dataOd().isAfter(request.dataDo())) {
            throw new IllegalArgumentException("Data rozpoczęcia targów nie może być późniejsza niż data zakończenia");
        }
    }

    private BusinessRuleException nazwaZajeta(String nazwa) {
        return new BusinessRuleException("Targi o nazwie '" + nazwa + "' już istnieją");
    }
}
