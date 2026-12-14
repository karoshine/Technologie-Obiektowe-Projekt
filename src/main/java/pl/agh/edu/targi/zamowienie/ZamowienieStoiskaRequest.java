package pl.agh.edu.targi.zamowienie;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;

public record ZamowienieStoiskaRequest(
        @NotNull LocalDate dataZlozenia,
        @NotNull Long umowaId,
        @NotNull @DecimalMin(value = "0.00", inclusive = false, message = "musi być większa od 0") BigDecimal powierzchniaM2,
        @NotNull Long pozycjaCennikaId,
        Long wykonawcaId) {
}
