package pl.agh.edu.targi.auth;

import org.springframework.stereotype.Service;
import pl.agh.edu.targi.common.ForbiddenException;

@Service
public class UprawnieniaService {

    private final AktualnyUzytkownik aktualnyUzytkownik;

    public UprawnieniaService(AktualnyUzytkownik aktualnyUzytkownik) {
        this.aktualnyUzytkownik = aktualnyUzytkownik;
    }

    public KontekstUzytkownika aktualny() {
        return aktualnyUzytkownik.pobierz();
    }

    public void wymagajBiura() {
        if (aktualny().rola() != RolaUzytkownika.BIURO) {
            throw new ForbiddenException("Operacja dozwolona wyłącznie dla roli BIURO");
        }
    }

    public void wymagajBiuraLubKsiegowosci() {
        RolaUzytkownika rola = aktualny().rola();
        if (rola != RolaUzytkownika.BIURO && rola != RolaUzytkownika.KSIEGOWOSC) {
            throw new ForbiddenException("Operacja dozwolona wyłącznie dla ról BIURO oraz KSIEGOWOSC");
        }
    }

    public boolean czyWidziZamowienie(Long wykonawcaId) {
        KontekstUzytkownika kontekst = aktualny();
        if (kontekst.rola() == RolaUzytkownika.BIURO || kontekst.rola() == RolaUzytkownika.KSIEGOWOSC) {
            return true;
        }
        return wykonawcaId != null && wykonawcaId.equals(kontekst.dostawcaId());
    }

    public void wymagajOdczytuZamowienia(Long wykonawcaId) {
        if (!czyWidziZamowienie(wykonawcaId)) {
            throw new ForbiddenException("Brak dostępu do zamówienia innego wykonawcy");
        }
    }
}
