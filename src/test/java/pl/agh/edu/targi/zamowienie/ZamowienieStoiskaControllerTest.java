package pl.agh.edu.targi.zamowienie;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import pl.agh.edu.targi.cennik.Strefa;
import pl.agh.edu.targi.cennik.TypStoiska;
import pl.agh.edu.targi.common.BusinessRuleException;

@WebMvcTest(ZamowienieStoiskaController.class)
class ZamowienieStoiskaControllerTest {

    private static final String ZAMOWIENIE_JSON = """
            {
              "dataZlozenia": "2027-04-01",
              "umowaId": 1,
              "powierzchniaM2": %s,
              "pozycjaCennikaId": 2,
              "wykonawcaId": 3
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ZamowienieStoiskaService service;

    @Test
    void post_niedodatniaPowierzchnia_zwraca400() throws Exception {
        mockMvc.perform(post("/api/zamowienia-stoisk")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ZAMOWIENIE_JSON.formatted("0")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.szczegoly").value(hasItem(startsWith("powierzchniaM2: "))));
        verify(service, never()).create(any());
    }

    @Test
    void post_poprawneDane_zwraca201() throws Exception {
        when(service.create(any(ZamowienieStoiskaRequest.class))).thenReturn(new ZamowienieStoiskaResponse(
                10L, "ZAM/2027/0001", LocalDate.of(2027, 4, 1), 1L, "UM/2027/0001",
                new BigDecimal("24.00"), 2L, TypStoiska.STOISKO_ZABUDOWANE_PRZEZ_ORGANIZATORA,
                Strefa.PAWILON_CENTRALNY, new BigDecimal("600.00"), 3L, "ExpoBud", new BigDecimal("14400.00")));

        mockMvc.perform(post("/api/zamowienia-stoisk")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ZAMOWIENIE_JSON.formatted("24.00")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.numer").value("ZAM/2027/0001"))
                .andExpect(jsonPath("$.kwota").value(14400.00));
    }

    @Test
    void post_naruszenieRegulyBiznesowej_zwraca409() throws Exception {
        when(service.create(any(ZamowienieStoiskaRequest.class)))
                .thenThrow(new BusinessRuleException("Stoisko zabudowane wymaga wykonawcy"));

        mockMvc.perform(post("/api/zamowienia-stoisk")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ZAMOWIENIE_JSON.formatted("24.00")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.komunikat").value("Stoisko zabudowane wymaga wykonawcy"));
    }
}
