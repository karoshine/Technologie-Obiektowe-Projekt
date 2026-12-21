package pl.agh.edu.targi.zamowienie;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import pl.agh.edu.targi.firma.DostawcaUslug;
import pl.agh.edu.targi.umowa.Umowa;
import pl.agh.edu.targi.usluga.PozycjaCennikaUslug;

@Entity
@Table(name = "zamowienie_uslugi")
public class ZamowienieUslugi extends Zamowienie {

    @NotNull
    @DecimalMin(value = "0.00", inclusive = false)
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal ilosc;

    @Size(max = 1000)
    @Column(length = 1000)
    private String szczegoly;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pozycja_cennika_uslug_id", nullable = false)
    private PozycjaCennikaUslug pozycjaCennikaUslug;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "wykonawca_id", nullable = false)
    private DostawcaUslug wykonawca;

    protected ZamowienieUslugi() {
    }

    public ZamowienieUslugi(String numer, LocalDate dataZlozenia, Umowa umowa,
            PozycjaCennikaUslug pozycjaCennikaUslug, BigDecimal ilosc,
            DostawcaUslug wykonawca, String szczegoly) {
        super(numer, dataZlozenia, umowa);
        this.pozycjaCennikaUslug = pozycjaCennikaUslug;
        this.ilosc = ilosc;
        this.wykonawca = wykonawca;
        this.szczegoly = szczegoly;
    }

    @Override
    public BigDecimal obliczKwote() {
        return ilosc.multiply(pozycjaCennikaUslug.getCenaJednostkowa()).setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal getIlosc() {
        return ilosc;
    }

    public void setIlosc(BigDecimal ilosc) {
        this.ilosc = ilosc;
    }

    public String getSzczegoly() {
        return szczegoly;
    }

    public void setSzczegoly(String szczegoly) {
        this.szczegoly = szczegoly;
    }

    public PozycjaCennikaUslug getPozycjaCennikaUslug() {
        return pozycjaCennikaUslug;
    }

    public void setPozycjaCennikaUslug(PozycjaCennikaUslug pozycjaCennikaUslug) {
        this.pozycjaCennikaUslug = pozycjaCennikaUslug;
    }

    public DostawcaUslug getWykonawca() {
        return wykonawca;
    }

    public void setWykonawca(DostawcaUslug wykonawca) {
        this.wykonawca = wykonawca;
    }
}
