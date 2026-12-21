package pl.agh.edu.targi.firma;

import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.transaction.annotation.Transactional;
import pl.agh.edu.targi.auth.UprawnieniaService;
import pl.agh.edu.targi.common.BusinessRuleException;
import pl.agh.edu.targi.common.NotFoundException;

public abstract class AbstractFirmaService<T extends Firma, Q extends FirmaRequest, R> {

    private final FirmaBaseRepository<T> repository;
    private final FirmaRepository firmaRepository;
    private final UprawnieniaService uprawnieniaService;

    protected AbstractFirmaService(FirmaBaseRepository<T> repository, FirmaRepository firmaRepository,
            UprawnieniaService uprawnieniaService) {
        this.repository = repository;
        this.firmaRepository = firmaRepository;
        this.uprawnieniaService = uprawnieniaService;
    }

    @Transactional(readOnly = true)
    public List<R> findAll() {
        return repository.findAll(Sort.by("id")).stream()
                .map(this::doResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public R findById(Long id) {
        return doResponse(pobierz(id));
    }

    @Transactional
    public R create(Q request) {
        uprawnieniaService.wymagajBiura();
        if (firmaRepository.existsByNip(request.nip())) {
            throw nipZajety(request.nip());
        }
        return doResponse(repository.save(utworz(request)));
    }

    @Transactional
    public R update(Long id, Q request) {
        uprawnieniaService.wymagajBiura();
        T firma = pobierz(id);
        if (firmaRepository.existsByNipAndIdNot(request.nip(), id)) {
            throw nipZajety(request.nip());
        }
        firma.setNazwa(request.nazwa());
        firma.setNip(request.nip());
        firma.setAdres(request.adres().toAdres());
        firma.setPrzedstawiciel(request.przedstawiciel());
        firma.setEmail(request.email());
        uzupelnijPolaWlasne(firma, request);
        return doResponse(firma);
    }

    @Transactional
    public void delete(Long id) {
        uprawnieniaService.wymagajBiura();
        T firma = pobierz(id);
        sprawdzCzyMoznaUsunac(firma);
        repository.delete(firma);
    }

    protected abstract String nazwaTypu();

    protected abstract T utworz(Q request);

    protected abstract void uzupelnijPolaWlasne(T firma, Q request);

    protected abstract R doResponse(T firma);

    protected abstract void sprawdzCzyMoznaUsunac(T firma);

    private T pobierz(Long id) {
        return repository.findById(id).orElseThrow(() -> new NotFoundException(nazwaTypu(), id));
    }

    private BusinessRuleException nipZajety(String nip) {
        return new BusinessRuleException("NIP " + nip + " jest już zajęty przez inną firmę");
    }
}
