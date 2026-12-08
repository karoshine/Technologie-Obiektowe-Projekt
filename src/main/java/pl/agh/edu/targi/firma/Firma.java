package pl.agh.edu.targi.firma;

import jakarta.persistence.Column;
import jakarta.persistence.Embedded;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.Table;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;

@Entity
@Table(name = "firma")
@Inheritance(strategy = InheritanceType.JOINED)
public abstract class Firma {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(nullable = false)
    private String nazwa;

    @NotNull
    @Pattern(regexp = "\\d{10}", message = "musi składać się z 10 cyfr")
    @Column(nullable = false, unique = true, length = 10)
    private String nip;

    @Valid
    @NotNull
    @Embedded
    private Adres adres;

    @NotBlank
    @Column(nullable = false)
    private String przedstawiciel;

    @NotBlank
    @Email
    @Column(nullable = false)
    private String email;

    protected Firma() {
    }

    protected Firma(String nazwa, String nip, Adres adres, String przedstawiciel, String email) {
        this.nazwa = nazwa;
        this.nip = nip;
        this.adres = adres;
        this.przedstawiciel = przedstawiciel;
        this.email = email;
    }

    public Long getId() {
        return id;
    }

    public String getNazwa() {
        return nazwa;
    }

    public void setNazwa(String nazwa) {
        this.nazwa = nazwa;
    }

    public String getNip() {
        return nip;
    }

    public void setNip(String nip) {
        this.nip = nip;
    }

    public Adres getAdres() {
        return adres;
    }

    public void setAdres(Adres adres) {
        this.adres = adres;
    }

    public String getPrzedstawiciel() {
        return przedstawiciel;
    }

    public void setPrzedstawiciel(String przedstawiciel) {
        this.przedstawiciel = przedstawiciel;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }
}
