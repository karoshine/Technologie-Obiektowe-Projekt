package pl.agh.edu.targi.umowa;

import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.agh.edu.targi.auth.UprawnieniaService;
import pl.agh.edu.targi.common.BusinessRuleException;
import pl.agh.edu.targi.common.NotFoundException;
import pl.agh.edu.targi.firma.BiuroTargow;
import pl.agh.edu.targi.firma.BiuroTargowRepository;
import pl.agh.edu.targi.firma.FirmaKlient;
import pl.agh.edu.targi.firma.FirmaKlientRepository;
import pl.agh.edu.targi.targi.Targi;
import pl.agh.edu.targi.targi.TargiRepository;
import pl.agh.edu.targi.zamowienie.ZamowienieRepository;

@Service
public class UmowaService {

    private final UmowaRepository umowaRepository;
    private final FirmaKlientRepository klientRepository;
    private final BiuroTargowRepository biuroRepository;
    private final TargiRepository targiRepository;
    private final ZamowienieRepository zamowienieRepository;
    private final NumerUmowyGenerator numerGenerator;
    private final UprawnieniaService uprawnieniaService;

    public UmowaService(
            UmowaRepository umowaRepository,
            FirmaKlientRepository klientRepository,
            BiuroTargowRepository biuroRepository,
            TargiRepository targiRepository,
            ZamowienieRepository zamowienieRepository,
            NumerUmowyGenerator numerGenerator,
            UprawnieniaService uprawnieniaService) {
        this.umowaRepository = umowaRepository;
        this.klientRepository = klientRepository;
        this.biuroRepository = biuroRepository;
        this.targiRepository = targiRepository;
        this.zamowienieRepository = zamowienieRepository;
        this.numerGenerator = numerGenerator;
        this.uprawnieniaService = uprawnieniaService;
    }

    @Transactional(readOnly = true)
    public List<UmowaResponse> findAll() {
        return umowaRepository.findAll(Sort.by("id")).stream()
                .map(UmowaResponse::from)
                .toList();
    }

    @Transactional(readOnly = true)
    public UmowaResponse findById(Long id) {
        return UmowaResponse.from(pobierzUmowe(id));
    }

    @Transactional
    public UmowaResponse create(UmowaRequest request) {
        uprawnieniaService.wymagajBiura();
        FirmaKlient klient = pobierzKlienta(request.klientId());
        BiuroTargow biuro = pobierzBiuro(request.biuroId());
        Targi targi = pobierzTargi(request.targiId());
        sprawdzZgodnoscBiura(targi, biuro);

        String numer = numerGenerator.nastepnyNumer(request.dataZawarcia());
        Umowa zapisana = umowaRepository.save(new Umowa(numer, request.dataZawarcia(), klient, biuro, targi));
        return UmowaResponse.from(zapisana);
    }

    @Transactional
    public UmowaResponse update(Long id, UmowaRequest request) {
        uprawnieniaService.wymagajBiura();
        Umowa umowa = pobierzUmowe(id);
        FirmaKlient klient = pobierzKlienta(request.klientId());
        BiuroTargow biuro = pobierzBiuro(request.biuroId());
        Targi targi = pobierzTargi(request.targiId());
        sprawdzZgodnoscBiura(targi, biuro);

        umowa.setDataZawarcia(request.dataZawarcia());
        umowa.setKlient(klient);
        umowa.setBiuro(biuro);
        umowa.setTargi(targi);
        return UmowaResponse.from(umowa);
    }

    @Transactional
    public void delete(Long id) {
        uprawnieniaService.wymagajBiura();
        Umowa umowa = pobierzUmowe(id);
        if (zamowienieRepository.existsByUmowaId(id)) {
            throw new BusinessRuleException("Nie można usunąć umowy, która ma przypisane zamówienia");
        }
        umowaRepository.delete(umowa);
    }

    private Umowa pobierzUmowe(Long id) {
        return umowaRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Umowa", id));
    }

    private FirmaKlient pobierzKlienta(Long klientId) {
        return klientRepository.findById(klientId)
                .orElseThrow(() -> new NotFoundException("Klient", klientId));
    }

    private BiuroTargow pobierzBiuro(Long biuroId) {
        return biuroRepository.findById(biuroId)
                .orElseThrow(() -> new NotFoundException("Biuro targów", biuroId));
    }

    private Targi pobierzTargi(Long targiId) {
        return targiRepository.findById(targiId)
                .orElseThrow(() -> new NotFoundException("Targi", targiId));
    }

    private void sprawdzZgodnoscBiura(Targi targi, BiuroTargow biuro) {
        if (!targi.getBiuro().getId().equals(biuro.getId())) {
            throw new BusinessRuleException("Targi muszą należeć do tego samego biura targów co umowa");
        }
    }
}
