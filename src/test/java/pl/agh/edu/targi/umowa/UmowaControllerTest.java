package pl.agh.edu.targi.umowa;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import pl.agh.edu.targi.common.BusinessRuleException;

@WebMvcTest(UmowaController.class)
class UmowaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private UmowaService service;

    @Test
    void post_brakWymaganegoPola_zwraca400() throws Exception {
        mockMvc.perform(post("/api/umowy")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"dataZawarcia\": \"2027-03-01\"}"))
                .andExpect(status().isBadRequest());
        verify(service, never()).create(any());
    }

    @Test
    void post_poprawneDane_zwraca201() throws Exception {
        String json = """
                {
                  "dataZawarcia": "2027-03-01",
                  "klientId": 1,
                  "biuroId": 2,
                  "targiId": 3
                }
                """;
        when(service.create(any(UmowaRequest.class))).thenReturn(new UmowaResponse(
                10L, "UM/2027/0001", LocalDate.of(2027, 3, 1), 1L, "Softex", 2L, "Biuro Targów", 3L,
                "Targi Pracy 2027"));

        mockMvc.perform(post("/api/umowy")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.numer").value("UM/2027/0001"));
    }

    @Test
    void post_targiInnegoBiura_zwraca409() throws Exception {
        String json = """
                {
                  "dataZawarcia": "2027-03-01",
                  "klientId": 1,
                  "biuroId": 2,
                  "targiId": 3
                }
                """;
        when(service.create(any(UmowaRequest.class)))
                .thenThrow(new BusinessRuleException("Targi muszą należeć do tego samego biura targów co umowa"));

        mockMvc.perform(post("/api/umowy")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isConflict());
    }
}
