package pl.agh.edu.targi.zamowienie;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.time.LocalDate;

public record ZamowienieUslugiRequest(
        @NotNull LocalDate dataZlozenia,
        @NotNull Long umowaId,
        @NotNull Long pozycjaCennikaUslugId,
        @NotNull @DecimalMin(value = "0.00", inclusive = false, message = "musi być większa od 0") BigDecimal ilosc,
        @NotNull Long wykonawcaId,
        @Size(max = 1000) String szczegoly) {
}
