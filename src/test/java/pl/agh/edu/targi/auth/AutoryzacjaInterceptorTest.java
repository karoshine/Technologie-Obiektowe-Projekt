package pl.agh.edu.targi.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.hamcrest.Matchers;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;
import pl.agh.edu.targi.firma.DostawcaUslugRepository;

@WebMvcTest(controllers = AutoryzacjaInterceptorTest.TestAuthController.class)
@Import({
    WebMvcConfig.class,
    AktualnyUzytkownik.class,
    AutoryzacjaInterceptorTest.TestAuthController.class
})
class AutoryzacjaInterceptorTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private AktualnyUzytkownik aktualnyUzytkownik;

    @MockitoBean
    private DostawcaUslugRepository dostawcaUslugRepository;

    @Test
    void brakNaglowkaXRola_ustawiaDomyslnaRoleBiuro() throws Exception {
        mockMvc.perform(get("/api/test-auth"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rola").value("BIURO"))
                .andExpect(jsonPath("$.dostawcaId").isEmpty());
    }

    @Test
    void naglowekKsiegowoscMalymiLiterami_ustawiaRoleICzysciPoZadaniu() throws Exception {
        mockMvc.perform(get("/api/test-auth")
                        .header(AutoryzacjaInterceptor.NAGLOWEK_ROLA, " ksiegowosc "))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rola").value("KSIEGOWOSC"))
                .andExpect(jsonPath("$.dostawcaId").isEmpty());

        assertThat(aktualnyUzytkownik.pobierz()).isEqualTo(KontekstUzytkownika.domyslny());
    }

    @Test
    void naglowekDostawcaZIstniejacymId_ustawiaKontekstICzysciPoZadaniu() throws Exception {
        when(dostawcaUslugRepository.existsById(5L)).thenReturn(true);

        mockMvc.perform(get("/api/test-auth")
                        .header(AutoryzacjaInterceptor.NAGLOWEK_ROLA, "DOSTAWCA")
                        .header(AutoryzacjaInterceptor.NAGLOWEK_DOSTAWCA_ID, "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rola").value("DOSTAWCA"))
                .andExpect(jsonPath("$.dostawcaId").value(5));

        assertThat(aktualnyUzytkownik.pobierz()).isEqualTo(KontekstUzytkownika.domyslny());
    }

    @Test
    void nieznanaRola_zwraca400() throws Exception {
        mockMvc.perform(get("/api/test-auth")
                        .header(AutoryzacjaInterceptor.NAGLOWEK_ROLA, "ADMIN"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void rolaDostawcaBezNaglowkaId_zwraca400() throws Exception {
        mockMvc.perform(get("/api/test-auth")
                        .header(AutoryzacjaInterceptor.NAGLOWEK_ROLA, "DOSTAWCA"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void rolaDostawcaZNiepoprawnymId_zwraca400() throws Exception {
        mockMvc.perform(get("/api/test-auth")
                        .header(AutoryzacjaInterceptor.NAGLOWEK_ROLA, "DOSTAWCA")
                        .header(AutoryzacjaInterceptor.NAGLOWEK_DOSTAWCA_ID, "abc"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));

        mockMvc.perform(get("/api/test-auth")
                        .header(AutoryzacjaInterceptor.NAGLOWEK_ROLA, "DOSTAWCA")
                        .header(AutoryzacjaInterceptor.NAGLOWEK_DOSTAWCA_ID, "0"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    @Test
    void rolaDostawcaZNieistniejacymId_zwraca404() throws Exception {
        when(dostawcaUslugRepository.existsById(99L)).thenReturn(false);

        mockMvc.perform(get("/api/test-auth")
                        .header(AutoryzacjaInterceptor.NAGLOWEK_ROLA, "DOSTAWCA")
                        .header(AutoryzacjaInterceptor.NAGLOWEK_DOSTAWCA_ID, "99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.komunikat").value(Matchers.containsString("99")));
    }

    @Test
    void listaUzytkownikow_jestWylaczonaZInterceptora() throws Exception {
        mockMvc.perform(get("/api/auth/uzytkownicy")
                        .header(AutoryzacjaInterceptor.NAGLOWEK_ROLA, "NIEZNANA"))
                .andExpect(status().isOk())
                .andExpect(content().string("ok"));
    }

    @RestController
    static class TestAuthController {

        private final AktualnyUzytkownik aktualnyUzytkownik;

        TestAuthController(AktualnyUzytkownik aktualnyUzytkownik) {
            this.aktualnyUzytkownik = aktualnyUzytkownik;
        }

        @GetMapping("/api/test-auth")
        KontekstUzytkownika testAuth() {
            return aktualnyUzytkownik.pobierz();
        }

        @GetMapping("/api/auth/uzytkownicy")
        String uzytkownicy() {
            return "ok";
        }
    }
}
