package pl.agh.edu.targi.firma;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import java.util.Objects;

@Embeddable
public class Adres {

    @NotBlank
    @Column(nullable = false)
    private String ulica;

    @NotBlank
    @Pattern(regexp = "\\d{2}-\\d{3}", message = "musi mieć format NN-NNN")
    @Column(nullable = false, length = 6)
    private String kodPocztowy;

    @NotBlank
    @Column(nullable = false)
    private String miasto;

    protected Adres() {
    }

    public Adres(String ulica, String kodPocztowy, String miasto) {
        this.ulica = ulica;
        this.kodPocztowy = kodPocztowy;
        this.miasto = miasto;
    }

    public String getUlica() {
        return ulica;
    }

    public String getKodPocztowy() {
        return kodPocztowy;
    }

    public String getMiasto() {
        return miasto;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (!(o instanceof Adres inny)) {
            return false;
        }
        return Objects.equals(ulica, inny.ulica)
                && Objects.equals(kodPocztowy, inny.kodPocztowy)
                && Objects.equals(miasto, inny.miasto);
    }

    @Override
    public int hashCode() {
        return Objects.hash(ulica, kodPocztowy, miasto);
    }
}
