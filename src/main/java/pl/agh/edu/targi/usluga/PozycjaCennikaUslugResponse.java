package pl.agh.edu.targi.usluga;

import java.math.BigDecimal;
import pl.agh.edu.targi.firma.RodzajUslugi;

public record PozycjaCennikaUslugResponse(
        Long id,
        String kod,
        String nazwa,
        RodzajUslugi rodzajUslugi,
        JednostkaMiary jednostka,
        BigDecimal cenaJednostkowa,
        boolean wymagaZabudowyOrganizatora,
        boolean wymagaSzczegolow,
        String opisWymaganychSzczegolow) {

    public static PozycjaCennikaUslugResponse from(PozycjaCennikaUslug pozycja) {
        return new PozycjaCennikaUslugResponse(
                pozycja.getId(),
                pozycja.getKod(),
                pozycja.getNazwa(),
                pozycja.getRodzajUslugi(),
                pozycja.getJednostka(),
                pozycja.getCenaJednostkowa(),
                pozycja.isWymagaZabudowyOrganizatora(),
                pozycja.isWymagaSzczegolow(),
                pozycja.getOpisWymaganychSzczegolow());
    }
}