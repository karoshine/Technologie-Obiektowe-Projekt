package pl.agh.edu.targi.zamowienie;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import pl.agh.edu.targi.cennik.PozycjaCennika;
import pl.agh.edu.targi.firma.DostawcaUslug;
import pl.agh.edu.targi.umowa.Umowa;

@Entity
@Table(name = "zamowienie_stoiska")
public class ZamowienieStoiska extends Zamowienie {

    @NotNull
    @DecimalMin(value = "0.00", inclusive = false)
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal powierzchniaM2;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "pozycja_cennika_id", nullable = false)
    private PozycjaCennika pozycjaCennika;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "wykonawca_id")
    private DostawcaUslug wykonawca;

    protected ZamowienieStoiska() {
    }

    public ZamowienieStoiska(String numer, LocalDate dataZlozenia, Umowa umowa, BigDecimal powierzchniaM2,
            PozycjaCennika pozycjaCennika, DostawcaUslug wykonawca) {
        super(numer, dataZlozenia, umowa);
        this.powierzchniaM2 = powierzchniaM2;
        this.pozycjaCennika = pozycjaCennika;
        this.wykonawca = wykonawca;
    }

    @Override
    public BigDecimal obliczKwote() {
        return powierzchniaM2.multiply(pozycjaCennika.getCenaZaM2()).setScale(2, RoundingMode.HALF_UP);
    }

    public BigDecimal getPowierzchniaM2() {
        return powierzchniaM2;
    }

    public void setPowierzchniaM2(BigDecimal powierzchniaM2) {
        this.powierzchniaM2 = powierzchniaM2;
    }

    public PozycjaCennika getPozycjaCennika() {
        return pozycjaCennika;
    }

    public void setPozycjaCennika(PozycjaCennika pozycjaCennika) {
        this.pozycjaCennika = pozycjaCennika;
    }

    public DostawcaUslug getWykonawca() {
        return wykonawca;
    }

    public void setWykonawca(DostawcaUslug wykonawca) {
        this.wykonawca = wykonawca;
    }
}
