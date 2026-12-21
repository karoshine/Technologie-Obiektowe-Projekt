package pl.agh.edu.targi.usluga;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import pl.agh.edu.targi.firma.RodzajUslugi;

public record PozycjaCennikaUslugRequest(
        @NotBlank @Size(max = 40) String kod,
        @NotBlank String nazwa,
        @NotNull RodzajUslugi rodzajUslugi,
        @NotNull JednostkaMiary jednostka,
        @NotNull @DecimalMin(value = "0.00", inclusive = false, message = "musi być większa od 0")
        BigDecimal cenaJednostkowa,
        boolean wymagaZabudowyOrganizatora,
        boolean wymagaSzczegolow,
        @Size(max = 255) String opisWymaganychSzczegolow) {
}