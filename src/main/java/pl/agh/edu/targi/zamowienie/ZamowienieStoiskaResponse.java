package pl.agh.edu.targi.zamowienie;

import java.math.BigDecimal;
import java.time.LocalDate;
import pl.agh.edu.targi.cennik.PozycjaCennika;
import pl.agh.edu.targi.cennik.Strefa;
import pl.agh.edu.targi.cennik.TypStoiska;
import pl.agh.edu.targi.firma.DostawcaUslug;

public record ZamowienieStoiskaResponse(
        Long id,
        String numer,
        LocalDate dataZlozenia,
        Long umowaId,
        String numerUmowy,
        BigDecimal powierzchniaM2,
        Long pozycjaCennikaId,
        TypStoiska typStoiska,
        Strefa strefa,
        BigDecimal cenaZaM2,
        Long wykonawcaId,
        String nazwaWykonawcy,
        BigDecimal kwota) {

    public static ZamowienieStoiskaResponse from(ZamowienieStoiska zamowienie) {
        PozycjaCennika pozycja = zamowienie.getPozycjaCennika();
        DostawcaUslug wykonawca = zamowienie.getWykonawca();
        return new ZamowienieStoiskaResponse(
                zamowienie.getId(),
                zamowienie.getNumer(),
                zamowienie.getDataZlozenia(),
                zamowienie.getUmowa().getId(),
                zamowienie.getUmowa().getNumer(),
                zamowienie.getPowierzchniaM2(),
                pozycja.getId(),
                pozycja.getTypStoiska(),
                pozycja.getStrefa(),
                pozycja.getCenaZaM2(),
                wykonawca != null ? wykonawca.getId() : null,
                wykonawca != null ? wykonawca.getNazwa() : null,
                zamowienie.obliczKwote());
    }
}
