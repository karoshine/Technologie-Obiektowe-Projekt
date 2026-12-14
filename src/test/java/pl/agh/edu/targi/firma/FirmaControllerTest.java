package pl.agh.edu.targi.firma;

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

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import pl.agh.edu.targi.common.NotFoundException;

@WebMvcTest(FirmaKlientController.class)
class FirmaControllerTest {

    private static final String KLIENT_JSON = """
            {
              "nazwa": "Softex",
              "nip": "1234567890",
              "adres": {"ulica": "ul. Długa 1", "kodPocztowy": "30-001", "miasto": "Kraków"},
              "przedstawiciel": "Jan Nowak",
              "email": "%s",
              "branza": "IT"
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private FirmaKlientService service;

    @Test
    void post_blednyEmail_zwraca400() throws Exception {
        mockMvc.perform(post("/api/klienci")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(KLIENT_JSON.formatted("to-nie-email")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.szczegoly").value(hasItem(startsWith("email: "))));
        verify(service, never()).create(any());
    }

    @Test
    void post_poprawneDane_zwraca201ZUtworzonymKlientem() throws Exception {
        when(service.create(any(KlientRequest.class))).thenReturn(new KlientResponse(1L, "Softex", "1234567890",
                new AdresDto("ul. Długa 1", "30-001", "Kraków"), "Jan Nowak", "hr@softex.pl", "IT"));

        mockMvc.perform(post("/api/klienci")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(KLIENT_JSON.formatted("hr@softex.pl")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.adres.kodPocztowy").value("30-001"));
    }

    @Test
    void get_nieistniejacyKlient_zwraca404() throws Exception {
        when(service.findById(99L)).thenThrow(new NotFoundException("Klient", 99L));

        mockMvc.perform(get("/api/klienci/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.komunikat").value("Nie znaleziono: Klient o id 99"));
    }
}
