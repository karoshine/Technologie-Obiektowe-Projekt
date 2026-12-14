package pl.agh.edu.targi.firma;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

public record DostawcaRequest(
        @NotBlank String nazwa,
        @NotNull @Pattern(regexp = "\\d{10}", message = "musi składać się z 10 cyfr") String nip,
        @NotNull @Valid AdresDto adres,
        @NotBlank String przedstawiciel,
        @NotBlank @Email String email,
        @NotNull RodzajUslugi rodzajUslugi) implements FirmaRequest {
}
