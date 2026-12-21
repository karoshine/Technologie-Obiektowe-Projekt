package pl.agh.edu.targi.zamowienie;

import java.math.BigDecimal;
import java.time.LocalDate;
import pl.agh.edu.targi.firma.DostawcaUslug;
import pl.agh.edu.targi.firma.RodzajUslugi;
import pl.agh.edu.targi.usluga.JednostkaMiary;
import pl.agh.edu.targi.usluga.PozycjaCennikaUslug;

public record ZamowienieUslugiResponse(
        Long id,
        String numer,
        LocalDate dataZlozenia,
        Long umowaId,
        String numerUmowy,
        Long pozycjaCennikaUslugId,
        String kodUslugi,
        String nazwaUslugi,
        RodzajUslugi rodzajUslugi,
        JednostkaMiary jednostka,
        BigDecimal cenaJednostkowa,
        boolean wymagaZabudowyOrganizatora,
        BigDecimal ilosc,
        Long wykonawcaId,
        String nazwaWykonawcy,
        String szczegoly,
        BigDecimal kwota) {

    public static ZamowienieUslugiResponse from(ZamowienieUslugi zamowienie) {
        PozycjaCennikaUslug pozycja = zamowienie.getPozycjaCennikaUslug();
        DostawcaUslug wykonawca = zamowienie.getWykonawca();
        return new ZamowienieUslugiResponse(
                zamowienie.getId(),
                zamowienie.getNumer(),
                zamowienie.getDataZlozenia(),
                zamowienie.getUmowa().getId(),
                zamowienie.getUmowa().getNumer(),
                pozycja.getId(),
                pozycja.getKod(),
                pozycja.getNazwa(),
                pozycja.getRodzajUslugi(),
                pozycja.getJednostka(),
                pozycja.getCenaJednostkowa(),
                pozycja.isWymagaZabudowyOrganizatora(),
                zamowienie.getIlosc(),
                wykonawca.getId(),
                wykonawca.getNazwa(),
                zamowienie.getSzczegoly(),
                zamowienie.obliczKwote());
    }
}
