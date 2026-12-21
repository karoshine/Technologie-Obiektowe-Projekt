package pl.agh.edu.targi.umowa;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import pl.agh.edu.targi.firma.BiuroTargow;
import pl.agh.edu.targi.firma.FirmaKlient;
import pl.agh.edu.targi.targi.Targi;
import pl.agh.edu.targi.zamowienie.Zamowienie;

@Entity
@Table(name = "umowa")
public class Umowa {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(nullable = false, unique = true, length = 20)
    private String numer;

    @NotNull
    @Column(nullable = false)
    private LocalDate dataZawarcia;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "klient_id", nullable = false)
    private FirmaKlient klient;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "biuro_id", nullable = false)
    private BiuroTargow biuro;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "targi_id", nullable = false)
    private Targi targi;

    @OneToMany(mappedBy = "umowa")
    private List<Zamowienie> zamowienia = new ArrayList<>();

    protected Umowa() {
    }

    public Umowa(String numer, LocalDate dataZawarcia, FirmaKlient klient, BiuroTargow biuro, Targi targi) {
        this.numer = numer;
        this.dataZawarcia = dataZawarcia;
        this.klient = klient;
        this.biuro = biuro;
        this.targi = targi;
    }

    public Long getId() {
        return id;
    }

    public String getNumer() {
        return numer;
    }

    public void setNumer(String numer) {
        this.numer = numer;
    }

    public LocalDate getDataZawarcia() {
        return dataZawarcia;
    }

    public void setDataZawarcia(LocalDate dataZawarcia) {
        this.dataZawarcia = dataZawarcia;
    }

    public FirmaKlient getKlient() {
        return klient;
    }

    public void setKlient(FirmaKlient klient) {
        this.klient = klient;
    }

    public BiuroTargow getBiuro() {
        return biuro;
    }

    public void setBiuro(BiuroTargow biuro) {
        this.biuro = biuro;
    }

    public Targi getTargi() {
        return targi;
    }

    public void setTargi(Targi targi) {
        this.targi = targi;
    }

    public List<Zamowienie> getZamowienia() {
        return Collections.unmodifiableList(zamowienia);
    }
}
