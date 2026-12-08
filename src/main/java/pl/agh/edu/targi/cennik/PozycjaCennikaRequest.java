package pl.agh.edu.targi.cennik;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record PozycjaCennikaRequest(
        @NotNull TypStoiska typStoiska,
        @NotNull Strefa strefa,
        @NotNull @DecimalMin(value = "0.00", inclusive = false, message = "musi być większa od 0") BigDecimal cenaZaM2) {
}
