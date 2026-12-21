package pl.agh.edu.targi.auth;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.util.ReflectionTestUtils;
import org.springframework.test.web.servlet.MockMvc;
import pl.agh.edu.targi.firma.Adres;
import pl.agh.edu.targi.firma.DostawcaUslug;
import pl.agh.edu.targi.firma.DostawcaUslugRepository;
import pl.agh.edu.targi.firma.RodzajUslugi;

@WebMvcTest(AuthController.class)
@Import({WebMvcConfig.class, AktualnyUzytkownik.class, AuthService.class})
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private DostawcaUslugRepository dostawcaUslugRepository;

    private static DostawcaUslug dostawca(Long id, String nazwa, RodzajUslugi rodzajUslugi) {
        Adres adres = new Adres("ul. Targowa 1", "30-059", "Kraków");
        DostawcaUslug dostawca = new DostawcaUslug(
                nazwa, "1234567890", adres, "Jan Nowak", "kontakt@dostawca.pl", rodzajUslugi);
        ReflectionTestUtils.setField(dostawca, "id", id);
        return dostawca;
    }

    @Test
    void getUzytkownicy_zwracaBiuroKsiegowoscIPosortowanychDostawcow() throws Exception {
        when(dostawcaUslugRepository.findAll()).thenReturn(List.of(
                dostawca(2L, "ZetaHotel", RodzajUslugi.HOTEL),
                dostawca(1L, "AlfaBuild", RodzajUslugi.ZABUDOWA)));

        mockMvc.perform(get("/api/auth/uzytkownicy")
                        .header(AutoryzacjaInterceptor.NAGLOWEK_ROLA, "NIEZNANA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$[0].rola").value("BIURO"))
                .andExpect(jsonPath("$[0].dostawcaId").isEmpty())
                .andExpect(jsonPath("$[0].etykieta").value("Biuro targów"))
                .andExpect(jsonPath("$[1].rola").value("KSIEGOWOSC"))
                .andExpect(jsonPath("$[1].dostawcaId").isEmpty())
                .andExpect(jsonPath("$[1].etykieta").value("Księgowość"))
                .andExpect(jsonPath("$[2].rola").value("DOSTAWCA"))
                .andExpect(jsonPath("$[2].dostawcaId").value(1))
                .andExpect(jsonPath("$[2].etykieta").value("AlfaBuild (ZABUDOWA)"))
                .andExpect(jsonPath("$[2].rodzajUslugi").value("ZABUDOWA"))
                .andExpect(jsonPath("$[3].rola").value("DOSTAWCA"))
                .andExpect(jsonPath("$[3].dostawcaId").value(2))
                .andExpect(jsonPath("$[3].etykieta").value("ZetaHotel (HOTEL)"))
                .andExpect(jsonPath("$[3].rodzajUslugi").value("HOTEL"));
    }

    @Test
    void getJa_bezNaglowkow_zwracaDomyslnyProfilBiura() throws Exception {
        mockMvc.perform(get("/api/auth/ja"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rola").value("BIURO"))
                .andExpect(jsonPath("$.etykieta").value("Biuro targów"))
                .andExpect(jsonPath("$.dostawcaId").isEmpty());
    }

    @Test
    void getJa_zNaglowkiemKsiegowosc_zwracaProfilKsiegowosci() throws Exception {
        mockMvc.perform(get("/api/auth/ja")
                        .header(AutoryzacjaInterceptor.NAGLOWEK_ROLA, "KSIEGOWOSC"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rola").value("KSIEGOWOSC"))
                .andExpect(jsonPath("$.etykieta").value("Księgowość"))
                .andExpect(jsonPath("$.dostawcaId").isEmpty());
    }

    @Test
    void getJa_zNaglowkamiDostawcy_zwracaProfilDostawcy() throws Exception {
        DostawcaUslug hotel = dostawca(7L, "Hotel Expo", RodzajUslugi.HOTEL);
        when(dostawcaUslugRepository.existsById(7L)).thenReturn(true);
        when(dostawcaUslugRepository.findById(7L)).thenReturn(Optional.of(hotel));

        mockMvc.perform(get("/api/auth/ja")
                        .header(AutoryzacjaInterceptor.NAGLOWEK_ROLA, "DOSTAWCA")
                        .header(AutoryzacjaInterceptor.NAGLOWEK_DOSTAWCA_ID, "7"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rola").value("DOSTAWCA"))
                .andExpect(jsonPath("$.dostawcaId").value(7))
                .andExpect(jsonPath("$.rodzajUslugi").value("HOTEL"))
                .andExpect(jsonPath("$.etykieta").value("Hotel Expo (HOTEL)"));
    }

    @Test
    void getJa_zNieistniejacymDostawca_zwraca404() throws Exception {
        when(dostawcaUslugRepository.existsById(99L)).thenReturn(false);

        mockMvc.perform(get("/api/auth/ja")
                        .header(AutoryzacjaInterceptor.NAGLOWEK_ROLA, "DOSTAWCA")
                        .header(AutoryzacjaInterceptor.NAGLOWEK_DOSTAWCA_ID, "99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404));
    }
}
