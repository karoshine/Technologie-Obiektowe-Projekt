package pl.agh.edu.targi.umowa;

import java.time.LocalDate;

public record UmowaResponse(
        Long id,
        String numer,
        LocalDate dataZawarcia,
        Long klientId,
        String nazwaKlienta,
        Long biuroId,
        String nazwaBiura,
        Long targiId,
        String nazwaTargow) {

    public static UmowaResponse from(Umowa umowa) {
        return new UmowaResponse(
                umowa.getId(),
                umowa.getNumer(),
                umowa.getDataZawarcia(),
                umowa.getKlient().getId(),
                umowa.getKlient().getNazwa(),
                umowa.getBiuro().getId(),
                umowa.getBiuro().getNazwa(),
                umowa.getTargi().getId(),
                umowa.getTargi().getNazwa());
    }
}
