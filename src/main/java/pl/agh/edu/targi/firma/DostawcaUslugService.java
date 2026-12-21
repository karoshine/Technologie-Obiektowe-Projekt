package pl.agh.edu.targi.firma;

import org.springframework.stereotype.Service;
import pl.agh.edu.targi.auth.UprawnieniaService;
import pl.agh.edu.targi.common.BusinessRuleException;
import pl.agh.edu.targi.zamowienie.ZamowienieStoiskaRepository;

@Service
public class DostawcaUslugService extends AbstractFirmaService<DostawcaUslug, DostawcaRequest, DostawcaResponse> {

    private final ZamowienieStoiskaRepository zamowienieStoiskaRepository;

    public DostawcaUslugService(DostawcaUslugRepository repository, FirmaRepository firmaRepository,
            ZamowienieStoiskaRepository zamowienieStoiskaRepository, UprawnieniaService uprawnieniaService) {
        super(repository, firmaRepository, uprawnieniaService);
        this.zamowienieStoiskaRepository = zamowienieStoiskaRepository;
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
    }
}
