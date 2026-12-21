package pl.agh.edu.targi.usluga;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class JednostkaMiaryTest {

    @Test
    void czyWymagaCalkowitej_jednostkiSztukowe_zwracaTrue() {
        assertThat(JednostkaMiary.SZT.czyWymagaCalkowitej()).isTrue();
        assertThat(JednostkaMiary.STRONA.czyWymagaCalkowitej()).isTrue();
        assertThat(JednostkaMiary.OSOBA.czyWymagaCalkowitej()).isTrue();
        assertThat(JednostkaMiary.NOCLEG.czyWymagaCalkowitej()).isTrue();
        assertThat(JednostkaMiary.PRODUKT.czyWymagaCalkowitej()).isTrue();
    }

    @Test
    void czyWymagaCalkowitej_jednostkiMetryczne_zwracaFalse() {
        assertThat(JednostkaMiary.M.czyWymagaCalkowitej()).isFalse();
        assertThat(JednostkaMiary.M2.czyWymagaCalkowitej()).isFalse();
    }
}
