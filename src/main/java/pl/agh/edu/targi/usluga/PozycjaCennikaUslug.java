package pl.agh.edu.targi.usluga;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import pl.agh.edu.targi.firma.RodzajUslugi;

@Entity
@Table(name = "pozycja_cennika_uslug")
public class PozycjaCennikaUslug {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(nullable = false, unique = true, length = 40)
    private String kod;

    @NotBlank
    @Column(nullable = false)
    private String nazwa;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private RodzajUslugi rodzajUslugi;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private JednostkaMiary jednostka;

    @NotNull
    @DecimalMin(value = "0.00", inclusive = false)
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal cenaJednostkowa;

    @Column(nullable = false)
    private boolean wymagaZabudowyOrganizatora;

    @Column(nullable = false)
    private boolean wymagaSzczegolow;

    @Column(length = 255)
    private String opisWymaganychSzczegolow;

    protected PozycjaCennikaUslug() {
    }

    public PozycjaCennikaUslug(
            String kod,
            String nazwa,
            RodzajUslugi rodzajUslugi,
            JednostkaMiary jednostka,
            BigDecimal cenaJednostkowa,
            boolean wymagaZabudowyOrganizatora,
            boolean wymagaSzczegolow,
            String opisWymaganychSzczegolow) {
        this.kod = kod;
        this.nazwa = nazwa;
        this.rodzajUslugi = rodzajUslugi;
        this.jednostka = jednostka;
        this.cenaJednostkowa = cenaJednostkowa;
        this.wymagaZabudowyOrganizatora = wymagaZabudowyOrganizatora;
        this.wymagaSzczegolow = wymagaSzczegolow;
        this.opisWymaganychSzczegolow = opisWymaganychSzczegolow;
    }

    public Long getId() {
        return id;
    }

    public String getKod() {
        return kod;
    }

    public void setKod(String kod) {
        this.kod = kod;
    }

    public String getNazwa() {
        return nazwa;
    }

    public void setNazwa(String nazwa) {
        this.nazwa = nazwa;
    }

    public RodzajUslugi getRodzajUslugi() {
        return rodzajUslugi;
    }

    public void setRodzajUslugi(RodzajUslugi rodzajUslugi) {
        this.rodzajUslugi = rodzajUslugi;
    }

    public JednostkaMiary getJednostka() {
        return jednostka;
    }

    public void setJednostka(JednostkaMiary jednostka) {
        this.jednostka = jednostka;
    }

    public BigDecimal getCenaJednostkowa() {
        return cenaJednostkowa;
    }

    public void setCenaJednostkowa(BigDecimal cenaJednostkowa) {
        this.cenaJednostkowa = cenaJednostkowa;
    }

    public boolean isWymagaZabudowyOrganizatora() {
        return wymagaZabudowyOrganizatora;
    }

    public void setWymagaZabudowyOrganizatora(boolean wymagaZabudowyOrganizatora) {
        this.wymagaZabudowyOrganizatora = wymagaZabudowyOrganizatora;
    }

    public boolean isWymagaSzczegolow() {
        return wymagaSzczegolow;
    }

    public void setWymagaSzczegolow(boolean wymagaSzczegolow) {
        this.wymagaSzczegolow = wymagaSzczegolow;
    }

    public String getOpisWymaganychSzczegolow() {
        return opisWymaganychSzczegolow;
    }

    public void setOpisWymaganychSzczegolow(String opisWymaganychSzczegolow) {
        this.opisWymaganychSzczegolow = opisWymaganychSzczegolow;
    }
}
