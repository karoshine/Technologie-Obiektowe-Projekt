package pl.agh.edu.targi.cennik;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

@Entity
@Table(name = "pozycja_cennika",
        uniqueConstraints = @UniqueConstraint(columnNames = {"typ_stoiska", "strefa"}))
public class PozycjaCennika {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "typ_stoiska", nullable = false, length = 50)
    private TypStoiska typStoiska;

    @NotNull
    @Enumerated(EnumType.STRING)
    @Column(name = "strefa", nullable = false, length = 30)
    private Strefa strefa;

    @NotNull
    @DecimalMin(value = "0.00", inclusive = false)
    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal cenaZaM2;

    protected PozycjaCennika() {
    }

    public PozycjaCennika(TypStoiska typStoiska, Strefa strefa, BigDecimal cenaZaM2) {
        this.typStoiska = typStoiska;
        this.strefa = strefa;
        this.cenaZaM2 = cenaZaM2;
    }

    public Long getId() {
        return id;
    }

    public TypStoiska getTypStoiska() {
        return typStoiska;
    }

    public void setTypStoiska(TypStoiska typStoiska) {
        this.typStoiska = typStoiska;
    }

    public Strefa getStrefa() {
        return strefa;
    }

    public void setStrefa(Strefa strefa) {
        this.strefa = strefa;
    }

    public BigDecimal getCenaZaM2() {
        return cenaZaM2;
    }

    public void setCenaZaM2(BigDecimal cenaZaM2) {
        this.cenaZaM2 = cenaZaM2;
    }
}
