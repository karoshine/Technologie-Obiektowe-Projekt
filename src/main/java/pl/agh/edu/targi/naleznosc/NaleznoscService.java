package pl.agh.edu.targi.naleznosc;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.agh.edu.targi.auth.UprawnieniaService;
import pl.agh.edu.targi.common.BusinessRuleException;
import pl.agh.edu.targi.common.NotFoundException;

@Service
public class NaleznoscService {

    private final NaleznoscRepository naleznoscRepository;
    private final UprawnieniaService uprawnieniaService;

    public NaleznoscService(NaleznoscRepository naleznoscRepository, UprawnieniaService uprawnieniaService) {
        this.naleznoscRepository = naleznoscRepository;
        this.uprawnieniaService = uprawnieniaService;
    }

    @Transactional(readOnly = true)
    public List<NaleznoscResponse> findAll(StatusNaleznosci status) {
        uprawnieniaService.wymagajBiuraLubKsiegowosci();
        List<Naleznosc> naleznosci = status == null
                ? naleznoscRepository.findAll(Sort.by("id"))
                : naleznoscRepository.findByStatus(status).stream()
                        .sorted(Comparator.comparing(Naleznosc::getId, Comparator.nullsLast(Comparator.naturalOrder())))
                        .toList();
        return naleznosci.stream()
                .map(NaleznoscResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public NaleznoscResponse findById(Long id) {
        uprawnieniaService.wymagajBiuraLubKsiegowosci();
        return NaleznoscResponse.from(pobierz(id));
    }

    @Transactional
    public NaleznoscResponse oplac(Long id) {
        uprawnieniaService.wymagajBiuraLubKsiegowosci();
        Naleznosc naleznosc = pobierz(id);
        if (naleznosc.getStatus() == StatusNaleznosci.OPLACONA) {
            throw new BusinessRuleException("Należność o id " + id + " jest już opłacona");
        }
        naleznosc.setStatus(StatusNaleznosci.OPLACONA);
        naleznosc.setDataOplaty(LocalDate.now());
        return NaleznoscResponse.from(naleznosc);
    }

    @Transactional
    public NaleznoscResponse zmienTermin(Long id, ZmianaTerminuRequest request) {
        uprawnieniaService.wymagajBiuraLubKsiegowosci();
        Naleznosc naleznosc = pobierz(id);
        if (naleznosc.getStatus() == StatusNaleznosci.OPLACONA) {
            throw new BusinessRuleException("Nie można zmienić terminu płatności opłaconej należności");
        }
        naleznosc.setTerminPlatnosci(request.terminPlatnosci());
        return NaleznoscResponse.from(naleznosc);
    }

    private Naleznosc pobierz(Long id) {
        return naleznoscRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Należność", id));
    }
}
