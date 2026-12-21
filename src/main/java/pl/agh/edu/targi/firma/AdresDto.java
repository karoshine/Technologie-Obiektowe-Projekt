package pl.agh.edu.targi.firma;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record AdresDto(
        @NotBlank String ulica,
        @NotBlank @Pattern(regexp = "\\d{2}-\\d{3}", message = "musi mieć format NN-NNN") String kodPocztowy,
        @NotBlank String miasto) {

    public static AdresDto from(Adres adres) {
        return new AdresDto(adres.getUlica(), adres.getKodPocztowy(), adres.getMiasto());
    }

    public Adres toAdres() {
        return new Adres(ulica, kodPocztowy, miasto);
    }
}
