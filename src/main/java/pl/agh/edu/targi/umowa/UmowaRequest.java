package pl.agh.edu.targi.umowa;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record UmowaRequest(
        @NotNull LocalDate dataZawarcia,
        @NotNull Long klientId,
        @NotNull Long biuroId,
        @NotNull Long targiId) {
}
