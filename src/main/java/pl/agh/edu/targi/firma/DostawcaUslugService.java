package pl.agh.edu.targi.firma;

import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.agh.edu.targi.auth.UprawnieniaService;
import pl.agh.edu.targi.common.BusinessRuleException;
import pl.agh.edu.targi.zamowienie.ZamowienieStoiskaRepository;
import pl.agh.edu.targi.zamowienie.ZamowienieUslugiRepository;

@Service
public class DostawcaUslugService extends AbstractFirmaService<DostawcaUslug, DostawcaRequest, DostawcaResponse> {

    private final DostawcaUslugRepository dostawcaUslugRepository;
    private final ZamowienieStoiskaRepository zamowienieStoiskaRepository;
    private final ZamowienieUslugiRepository zamowienieUslugiRepository;

    public DostawcaUslugService(DostawcaUslugRepository repository, FirmaRepository firmaRepository,
                                ZamowienieStoiskaRepository zamowienieStoiskaRepository,
                                ZamowienieUslugiRepository zamowienieUslugiRepository, UprawnieniaService uprawnieniaService) {
        super(repository, firmaRepository, uprawnieniaService);
        this.dostawcaUslugRepository = repository;
        this.zamowienieStoiskaRepository = zamowienieStoiskaRepository;
        this.zamowienieUslugiRepository = zamowienieUslugiRepository;
    }

    @Transactional(readOnly = true)
    public List<DostawcaResponse> findAll(RodzajUslugi rodzajUslugi) {
        if (rodzajUslugi == null) {
            return findAll();
        }
        return dostawcaUslugRepository.findByRodzajUslugi(rodzajUslugi).stream()
                .sorted(Comparator.comparing(DostawcaUslug::getId))
                .map(this::doResponse)
                .toList();
    }

    @Override
    protected String nazwaTypu() {
        return "Dostawca usług";
    }

    @Override
    protected DostawcaUslug utworz(DostawcaRequest request) {
        return new DostawcaUslug(request.nazwa(), request.nip(), request.adres().toAdres(),
                request.przedstawiciel(), request.email(), request.rodzajUslugi());
    }

    @Override
    protected void uzupelnijPolaWlasne(DostawcaUslug dostawca, DostawcaRequest request) {
        dostawca.setRodzajUslugi(request.rodzajUslugi());
    }

    @Override
    protected DostawcaResponse doResponse(DostawcaUslug dostawca) {
        return DostawcaResponse.from(dostawca);
    }

    @Override
    protected void sprawdzCzyMoznaUsunac(DostawcaUslug dostawca) {
        if (zamowienieStoiskaRepository.existsByWykonawcaId(dostawca.getId())) {
            throw new BusinessRuleException(
                    "Nie można usunąć dostawcy " + dostawca.getNazwa() + ": jest wykonawcą zamówienia stoiska");
        }
        if (zamowienieUslugiRepository.existsByWykonawcaId(dostawca.getId())) {
            throw new BusinessRuleException("Nie można usunąć dostawcy " + dostawca.getNazwa()
                    + ": jest wykonawcą zamówienia usługi dodatkowej");
        }
    }
}