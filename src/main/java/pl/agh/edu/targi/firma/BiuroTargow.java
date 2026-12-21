package pl.agh.edu.targi.firma;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "biuro_targow")
public class BiuroTargow extends Firma {

    protected BiuroTargow() {
    }

    public BiuroTargow(String nazwa, String nip, Adres adres, String przedstawiciel, String email) {
        super(nazwa, nip, adres, przedstawiciel, email);
    }
}
