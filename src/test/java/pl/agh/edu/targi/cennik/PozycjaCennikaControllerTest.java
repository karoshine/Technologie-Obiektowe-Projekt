package pl.agh.edu.targi.cennik;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import pl.agh.edu.targi.common.BusinessRuleException;
import pl.agh.edu.targi.common.NotFoundException;

@WebMvcTest(PozycjaCennikaController.class)
class PozycjaCennikaControllerTest {

    private static final String CENNIK_JSON = """
            {
              "typStoiska": "STOISKO_ZABUDOWANE_PRZEZ_ORGANIZATORA",
              "strefa": "PAWILON_CENTRALNY",
              "cenaZaM2": %s
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PozycjaCennikaService service;

    @Test
    void post_niedodatniaCena_zwraca400() throws Exception {
        mockMvc.perform(post("/api/cennik")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CENNIK_JSON.formatted("0")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.szczegoly").value(hasItem(startsWith("cenaZaM2: "))));
        verify(service, never()).create(any());
    }

    @Test
    void post_poprawneDane_zwraca201() throws Exception {
        when(service.create(any(PozycjaCennikaRequest.class))).thenReturn(new PozycjaCennikaResponse(
                1L, TypStoiska.STOISKO_ZABUDOWANE_PRZEZ_ORGANIZATORA, Strefa.PAWILON_CENTRALNY,
                new BigDecimal("650.00")));

        mockMvc.perform(post("/api/cennik")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CENNIK_JSON.formatted("650.00")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.cenaZaM2").value(650.00));
    }

    @Test
    void post_duplikatPary_zwraca409() throws Exception {
        when(service.create(any(PozycjaCennikaRequest.class)))
                .thenThrow(new BusinessRuleException("Pozycja cennika dla tej pary już istnieje"));

        mockMvc.perform(post("/api/cennik")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(CENNIK_JSON.formatted("650.00")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.komunikat").value("Pozycja cennika dla tej pary już istnieje"));
    }

    @Test
    void get_nieistniejaceId_zwraca404() throws Exception {
        when(service.findById(99L)).thenThrow(new NotFoundException("Pozycja cennika", 99L));

        mockMvc.perform(get("/api/cennik/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.komunikat").value("Nie znaleziono: Pozycja cennika o id 99"));
    }
}
