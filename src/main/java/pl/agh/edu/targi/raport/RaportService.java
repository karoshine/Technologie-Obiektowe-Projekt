package pl.agh.edu.targi.raport;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.agh.edu.targi.umowa.Umowa;
import pl.agh.edu.targi.umowa.UmowaRepository;
import pl.agh.edu.targi.zamowienie.Zamowienie;
import pl.agh.edu.targi.zamowienie.ZamowienieStoiska;

@Service
public class RaportService {

    private final UmowaRepository umowaRepository;

    public RaportService(UmowaRepository umowaRepository) {
        this.umowaRepository = umowaRepository;
    }

    @Transactional(readOnly = true)
    public List<UmowaRaportDto> raportUmow() {
        return umowaRepository.findAll(Sort.by("numer")).stream()
                .map(this::doWierszaRaportu)
                .toList();
    }

    private UmowaRaportDto doWierszaRaportu(Umowa umowa) {
        BigDecimal sumaPowierzchni = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);
        BigDecimal sumaKwot = BigDecimal.ZERO.setScale(2, RoundingMode.HALF_UP);

        for (Zamowienie zamowienie : umowa.getZamowienia()) {
            if (zamowienie instanceof ZamowienieStoiska stoisko) {
                sumaPowierzchni = sumaPowierzchni.add(stoisko.getPowierzchniaM2());
            }
            sumaKwot = sumaKwot.add(zamowienie.obliczKwote());
        }

        return new UmowaRaportDto(
                umowa.getNumer(),
                umowa.getKlient().getNazwa(),
                sumaPowierzchni.setScale(2, RoundingMode.HALF_UP),
                sumaKwot.setScale(2, RoundingMode.HALF_UP));
    }
}
