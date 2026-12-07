package pl.agh.edu.targi.naleznosc;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public record ZmianaTerminuRequest(
        @NotNull LocalDate terminPlatnosci) {
}
