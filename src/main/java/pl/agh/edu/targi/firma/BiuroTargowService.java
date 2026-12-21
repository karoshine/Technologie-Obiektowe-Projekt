package pl.agh.edu.targi.firma;

import org.springframework.stereotype.Service;
import pl.agh.edu.targi.auth.UprawnieniaService;
import pl.agh.edu.targi.common.BusinessRuleException;
import pl.agh.edu.targi.targi.TargiRepository;
import pl.agh.edu.targi.umowa.UmowaRepository;

@Service
public class BiuroTargowService extends AbstractFirmaService<BiuroTargow, BiuroRequest, BiuroResponse> {

    private final TargiRepository targiRepository;
    private final UmowaRepository umowaRepository;

    public BiuroTargowService(BiuroTargowRepository repository, FirmaRepository firmaRepository,
            TargiRepository targiRepository, UmowaRepository umowaRepository,
            UprawnieniaService uprawnieniaService) {
        super(repository, firmaRepository, uprawnieniaService);
        this.targiRepository = targiRepository;
        this.umowaRepository = umowaRepository;
    }

    @Override
    protected String nazwaTypu() {
        return "Biuro targów";
    }

    @Override
    protected BiuroTargow utworz(BiuroRequest request) {
        return new BiuroTargow(request.nazwa(), request.nip(), request.adres().toAdres(),
                request.przedstawiciel(), request.email());
    }

    @Override
    protected void uzupelnijPolaWlasne(BiuroTargow biuro, BiuroRequest request) {
    }

    @Override
    protected BiuroResponse doResponse(BiuroTargow biuro) {
        return BiuroResponse.from(biuro);
    }

    @Override
    protected void sprawdzCzyMoznaUsunac(BiuroTargow biuro) {
        if (targiRepository.existsByBiuroId(biuro.getId())) {
            throw new BusinessRuleException("Nie można usunąć biura " + biuro.getNazwa() + ": organizuje targi");
        }
        if (umowaRepository.existsByBiuroId(biuro.getId())) {
            throw new BusinessRuleException("Nie można usunąć biura " + biuro.getNazwa() + ": ma zawarte umowy");
        }
    }
}
