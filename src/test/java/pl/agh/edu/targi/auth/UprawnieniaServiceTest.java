package pl.agh.edu.targi.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import pl.agh.edu.targi.common.ForbiddenException;

class UprawnieniaServiceTest {

    private final AktualnyUzytkownik aktualnyUzytkownik = new AktualnyUzytkownik();
    private final UprawnieniaService uprawnieniaService = new UprawnieniaService(aktualnyUzytkownik);

    @AfterEach
    void tearDown() {
        aktualnyUzytkownik.wyczysc();
    }

    @Test
    void domyslnyKontekst_bezUstawienia_zwracaBiuroIMaPelnyDostep() {
        assertThat(uprawnieniaService.aktualny())
                .isEqualTo(new KontekstUzytkownika(RolaUzytkownika.BIURO, null));
        assertThatCode(uprawnieniaService::wymagajBiura).doesNotThrowAnyException();
        assertThatCode(uprawnieniaService::wymagajBiuraLubKsiegowosci).doesNotThrowAnyException();
        assertThat(uprawnieniaService.czyWidziZamowienie(null)).isTrue();
        assertThat(uprawnieniaService.czyWidziZamowienie(5L)).isTrue();
    }

    @Test
    void ksiegowosc_blokujeZapisAlePozwalaNaOdczytFinansowIZamowien() {
        aktualnyUzytkownik.ustaw(new KontekstUzytkownika(RolaUzytkownika.KSIEGOWOSC, null));

        assertThatThrownBy(uprawnieniaService::wymagajBiura)
                .isInstanceOf(ForbiddenException.class);
        assertThatCode(uprawnieniaService::wymagajBiuraLubKsiegowosci).doesNotThrowAnyException();
        assertThat(uprawnieniaService.czyWidziZamowienie(null)).isTrue();
        assertThat(uprawnieniaService.czyWidziZamowienie(12L)).isTrue();
        assertThatCode(() -> uprawnieniaService.wymagajOdczytuZamowienia(12L)).doesNotThrowAnyException();
    }

    @Test
    void dostawca_widziTylkoWlasneZamowieniaIBlokujeBiuroOrazKsiegowosc() {
        aktualnyUzytkownik.ustaw(new KontekstUzytkownika(RolaUzytkownika.DOSTAWCA, 7L));

        assertThatThrownBy(uprawnieniaService::wymagajBiura)
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(uprawnieniaService::wymagajBiuraLubKsiegowosci)
                .isInstanceOf(ForbiddenException.class);

        assertThat(uprawnieniaService.czyWidziZamowienie(7L)).isTrue();
        assertThatCode(() -> uprawnieniaService.wymagajOdczytuZamowienia(7L)).doesNotThrowAnyException();

        assertThat(uprawnieniaService.czyWidziZamowienie(8L)).isFalse();
        assertThat(uprawnieniaService.czyWidziZamowienie(null)).isFalse();
        assertThatThrownBy(() -> uprawnieniaService.wymagajOdczytuZamowienia(8L))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> uprawnieniaService.wymagajOdczytuZamowienia(null))
                .isInstanceOf(ForbiddenException.class);
    }

    @Test
    void wyczysc_przywracaDomyslnaRoleBiuro() {
        aktualnyUzytkownik.ustaw(new KontekstUzytkownika(RolaUzytkownika.DOSTAWCA, 3L));
        aktualnyUzytkownik.wyczysc();

        assertThat(uprawnieniaService.aktualny().rola()).isEqualTo(RolaUzytkownika.BIURO);
        assertThat(uprawnieniaService.aktualny().dostawcaId()).isNull();
    }
}
