package pl.agh.edu.targi.naleznosc;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import pl.agh.edu.targi.zamowienie.Zamowienie;

@Entity
@Table(name = "naleznosc")
public class Naleznosc {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal kwota;

    @NotNull
    @Column(nullable = false)
    private LocalDate terminPlatnosci;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 20)
    private StatusNaleznosci status;

    private LocalDate dataOplaty;

    @NotNull
    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "zamowienie_id", nullable = false, unique = true)
    private Zamowienie zamowienie;

    protected Naleznosc() {
    }

    public Naleznosc(Zamowienie zamowienie, BigDecimal kwota, LocalDate terminPlatnosci, StatusNaleznosci status) {
        this.zamowienie = zamowienie;
        this.kwota = kwota;
        this.terminPlatnosci = terminPlatnosci;
        this.status = status;
    }

    public Long getId() {
        return id;
    }

    public BigDecimal getKwota() {
        return kwota;
    }

    public void setKwota(BigDecimal kwota) {
        this.kwota = kwota;
    }

    public LocalDate getTerminPlatnosci() {
        return terminPlatnosci;
    }

    public void setTerminPlatnosci(LocalDate terminPlatnosci) {
        this.terminPlatnosci = terminPlatnosci;
    }

    public StatusNaleznosci getStatus() {
        return status;
    }

    public void setStatus(StatusNaleznosci status) {
        this.status = status;
    }

    public LocalDate getDataOplaty() {
        return dataOplaty;
    }

    public void setDataOplaty(LocalDate dataOplaty) {
        this.dataOplaty = dataOplaty;
    }

    public Zamowienie getZamowienie() {
        return zamowienie;
    }
}
