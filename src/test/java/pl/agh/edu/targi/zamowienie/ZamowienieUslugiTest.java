package pl.agh.edu.targi.zamowienie;

import static org.assertj.core.api.Assertions.assertThat;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import pl.agh.edu.targi.firma.RodzajUslugi;
import pl.agh.edu.targi.usluga.JednostkaMiary;
import pl.agh.edu.targi.usluga.PozycjaCennikaUslug;

class ZamowienieUslugiTest {

    private static ZamowienieUslugi zamowienie(JednostkaMiary jednostka, String ilosc, String cena) {
        PozycjaCennikaUslug pozycja = new PozycjaCennikaUslug(
                "TEST", "Usługa testowa", RodzajUslugi.PLASTYK, jednostka,
                new BigDecimal(cena), false, false, null);
        return new ZamowienieUslugi("ZAM/2027/0010", LocalDate.of(2027, 3, 5), null,
                pozycja, new BigDecimal(ilosc), null, "KR 12345");
    }

    @Test
    void obliczKwote_3SztukiPo120_zwraca360() {
        assertThat(zamowienie(JednostkaMiary.SZT, "3", "120.00").obliczKwote())
                .isEqualTo(new BigDecimal("360.00"));
    }

    @Test
    void obliczKwote_ulamekMetraBanera_zaokraglaDoGroszy() {
        assertThat(zamowienie(JednostkaMiary.M, "4.25", "199.99").obliczKwote())
                .isEqualTo(new BigDecimal("849.96"));
    }

    @Test
    void obliczKwote_dokladniePolGrosza_zaokraglaWGore() {
        assertThat(zamowienie(JednostkaMiary.M2, "2.5", "0.01").obliczKwote())
                .isEqualTo(new BigDecimal("0.03"));
    }

    @Test
    void obliczKwote_wywolanePrzezTypBazowy_dzialaPolimorficznie() {
        Zamowienie zamowienie = zamowienie(JednostkaMiary.NOCLEG, "4", "320.00");

        assertThat(zamowienie.obliczKwote()).isEqualTo(new BigDecimal("1280.00"));
    }
}
