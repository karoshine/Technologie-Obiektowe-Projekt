package pl.agh.edu.targi.zamowienie;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import pl.agh.edu.targi.cennik.PozycjaCennika;
import pl.agh.edu.targi.cennik.Strefa;
import pl.agh.edu.targi.cennik.TypStoiska;

class ZamowienieStoiskaTest {

    private static ZamowienieStoiska zamowienie(String powierzchnia, String cena) {
        PozycjaCennika pozycja = new PozycjaCennika(TypStoiska.POWIERZCHNIA_POD_WLASNA_ZABUDOWE,
                Strefa.PAWILON_CENTRALNY, new BigDecimal(cena));
        return new ZamowienieStoiska("ZAM/2027/0001", LocalDate.of(2027, 3, 1), null,
                new BigDecimal(powierzchnia), pozycja, null);
    }

    @Test
    void obliczKwote_24m2Po600_zwraca14400() {
        assertThat(zamowienie("24", "600.00").obliczKwote()).isEqualTo(new BigDecimal("14400.00"));
    }

    @Test
    void obliczKwote_powierzchniaUlamkowa_zaokraglaDoGroszy() {
        assertThat(zamowienie("10.5", "333.33").obliczKwote()).isEqualTo(new BigDecimal("3499.97"));
    }

    @Test
    void obliczKwote_dokladniePolGrosza_zaokraglaWGore() {
        assertThat(zamowienie("2.5", "0.01").obliczKwote()).isEqualTo(new BigDecimal("0.03"));
    }

    @Test
    void obliczKwote_wywolanePrzezTypBazowy_dzialaPolimorficznie() {
        Zamowienie zamowienie = zamowienie("2", "100.00");

        assertThat(zamowienie.obliczKwote()).isEqualTo(new BigDecimal("200.00"));
    }
}
