package pl.agh.edu.targi.zamowienie;

import java.math.BigDecimal;
import java.time.LocalDate;
import pl.agh.edu.targi.firma.RodzajUslugi;
import pl.agh.edu.targi.naleznosc.StatusNaleznosci;

public record ZamowienieZbiorczeResponse(
        Long id,
        String numer,
        String typ,
        LocalDate dataZlozenia,
        Long umowaId,
        String numerUmowy,
        String nazwaKlienta,
        String opis,
        Long wykonawcaId,
        String nazwaWykonawcy,
        RodzajUslugi rodzajUslugi,
        BigDecimal kwota,
        StatusNaleznosci statusNaleznosci) {
}
