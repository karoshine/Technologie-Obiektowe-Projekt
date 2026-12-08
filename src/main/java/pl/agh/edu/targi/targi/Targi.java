package pl.agh.edu.targi.targi;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import pl.agh.edu.targi.firma.BiuroTargow;

@Entity
@Table(name = "targi")
public class Targi {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(nullable = false, unique = true)
    private String nazwa;

    @NotNull
    @Column(nullable = false)
    private LocalDate dataOd;

    @NotNull
    @Column(nullable = false)
    private LocalDate dataDo;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "biuro_id", nullable = false)
    private BiuroTargow biuro;

    protected Targi() {
    }

    public Targi(String nazwa, LocalDate dataOd, LocalDate dataDo, BiuroTargow biuro) {
        this.nazwa = nazwa;
        this.dataOd = dataOd;
        this.dataDo = dataDo;
        this.biuro = biuro;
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

    public LocalDate getDataOd() {
        return dataOd;
    }

    public void setDataOd(LocalDate dataOd) {
        this.dataOd = dataOd;
    }

    public LocalDate getDataDo() {
        return dataDo;
    }

    public void setDataDo(LocalDate dataDo) {
        this.dataDo = dataDo;
    }

    public BiuroTargow getBiuro() {
        return biuro;
    }

    public void setBiuro(BiuroTargow biuro) {
        this.biuro = biuro;
    }
}
