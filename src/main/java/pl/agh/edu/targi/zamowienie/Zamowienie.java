package pl.agh.edu.targi.zamowienie;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import pl.agh.edu.targi.umowa.Umowa;

@Entity
@Table(name = "zamowienie")
@Inheritance(strategy = InheritanceType.JOINED)
public abstract class Zamowienie {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Column(nullable = false, unique = true, length = 20)
    private String numer;

    @NotNull
    @Column(nullable = false)
    private LocalDate dataZlozenia;

    @NotNull
    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "umowa_id", nullable = false)
    private Umowa umowa;

    protected Zamowienie() {
    }

    protected Zamowienie(String numer, LocalDate dataZlozenia, Umowa umowa) {
        this.numer = numer;
        this.dataZlozenia = dataZlozenia;
        this.umowa = umowa;
    }

    public abstract BigDecimal obliczKwote();

    public Long getId() {
        return id;
    }

    public String getNumer() {
        return numer;
    }

    public void setNumer(String numer) {
        this.numer = numer;
    }

    public LocalDate getDataZlozenia() {
        return dataZlozenia;
    }

    public void setDataZlozenia(LocalDate dataZlozenia) {
        this.dataZlozenia = dataZlozenia;
    }

    public Umowa getUmowa() {
        return umowa;
    }

    public void setUmowa(Umowa umowa) {
        this.umowa = umowa;
    }
}
