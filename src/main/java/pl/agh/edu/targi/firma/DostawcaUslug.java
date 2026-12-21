package pl.agh.edu.targi.firma;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;

@Entity
@Table(name = "dostawca_uslug")
public class DostawcaUslug extends Firma {

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private RodzajUslugi rodzajUslugi;

    protected DostawcaUslug() {
    }

    public DostawcaUslug(String nazwa, String nip, Adres adres, String przedstawiciel, String email,
            RodzajUslugi rodzajUslugi) {
        super(nazwa, nip, adres, przedstawiciel, email);
        this.rodzajUslugi = rodzajUslugi;
    }

    public RodzajUslugi getRodzajUslugi() {
        return rodzajUslugi;
    }

    public void setRodzajUslugi(RodzajUslugi rodzajUslugi) {
        this.rodzajUslugi = rodzajUslugi;
    }
}
