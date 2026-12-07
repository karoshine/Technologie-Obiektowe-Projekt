package pl.agh.edu.targi.cennik;

import java.math.BigDecimal;

public record PozycjaCennikaResponse(
        Long id,
        TypStoiska typStoiska,
        Strefa strefa,
        BigDecimal cenaZaM2) {

    public static PozycjaCennikaResponse from(PozycjaCennika pozycja) {
        return new PozycjaCennikaResponse(
                pozycja.getId(),
                pozycja.getTypStoiska(),
                pozycja.getStrefa(),
                pozycja.getCenaZaM2());
    }
}
