package pl.agh.edu.targi.firma;

import org.springframework.stereotype.Service;
import pl.agh.edu.targi.auth.UprawnieniaService;
import pl.agh.edu.targi.common.BusinessRuleException;
import pl.agh.edu.targi.umowa.UmowaRepository;

@Service
public class FirmaKlientService extends AbstractFirmaService<FirmaKlient, KlientRequest, KlientResponse> {

    private final UmowaRepository umowaRepository;

    public FirmaKlientService(FirmaKlientRepository repository, FirmaRepository firmaRepository,
            UmowaRepository umowaRepository, UprawnieniaService uprawnieniaService) {
        super(repository, firmaRepository, uprawnieniaService);
        this.umowaRepository = umowaRepository;
    }

    @Override
    protected String nazwaTypu() {
        return "Klient";
    }

    @Override
    protected FirmaKlient utworz(KlientRequest request) {
        return new FirmaKlient(request.nazwa(), request.nip(), request.adres().toAdres(),
                request.przedstawiciel(), request.email(), request.branza());
    }

    @Override
    protected void uzupelnijPolaWlasne(FirmaKlient klient, KlientRequest request) {
        klient.setBranza(request.branza());
    }

    @Override
    protected KlientResponse doResponse(FirmaKlient klient) {
        return KlientResponse.from(klient);
    }

    @Override
    protected void sprawdzCzyMoznaUsunac(FirmaKlient klient) {
        if (umowaRepository.existsByKlientId(klient.getId())) {
            throw new BusinessRuleException("Nie można usunąć klienta " + klient.getNazwa() + ": ma zawarte umowy");
        }
    }
}
