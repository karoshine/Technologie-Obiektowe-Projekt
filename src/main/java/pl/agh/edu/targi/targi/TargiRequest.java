package pl.agh.edu.targi.targi;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record TargiRequest(
        @NotBlank String nazwa,
        @NotNull LocalDate dataOd,
        @NotNull LocalDate dataDo,
        @NotNull Long biuroId) {

    @AssertTrue(message = "dataOd nie może być późniejsza niż dataDo")
    public boolean isZakresDatPoprawny() {
        return dataOd == null || dataDo == null || !dataOd.isAfter(dataDo);
    }
}
