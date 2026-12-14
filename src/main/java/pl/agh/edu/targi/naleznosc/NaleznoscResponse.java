package pl.agh.edu.targi.naleznosc;

import java.math.BigDecimal;
import java.time.LocalDate;
import pl.agh.edu.targi.zamowienie.Zamowienie;

public record NaleznoscResponse(
        Long id,
        Long zamowienieId,
        String numerZamowienia,
        BigDecimal kwota,
        LocalDate terminPlatnosci,
        StatusNaleznosci status,
        LocalDate dataOplaty) {

    public static NaleznoscResponse from(Naleznosc naleznosc) {
        Zamowienie zamowienie = naleznosc.getZamowienie();
        return new NaleznoscResponse(
                naleznosc.getId(),
                zamowienie.getId(),
                zamowienie.getNumer(),
                naleznosc.getKwota(),
                naleznosc.getTerminPlatnosci(),
                naleznosc.getStatus(),
                naleznosc.getDataOplaty());
    }
}
