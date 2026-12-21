package pl.agh.edu.targi.firma;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;

@Entity
@Table(name = "firma_klient")
public class FirmaKlient extends Firma {

    private String branza;

    protected FirmaKlient() {
    }

    public FirmaKlient(String nazwa, String nip, Adres adres, String przedstawiciel, String email, String branza) {
        super(nazwa, nip, adres, przedstawiciel, email);
        this.branza = branza;
    }

    public String getBranza() {
        return branza;
    }

    public void setBranza(String branza) {
        this.branza = branza;
    }
}
