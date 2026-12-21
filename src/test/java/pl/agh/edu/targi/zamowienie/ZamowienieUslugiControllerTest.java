package pl.agh.edu.targi.zamowienie;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import pl.agh.edu.targi.common.BusinessRuleException;
import pl.agh.edu.targi.common.ForbiddenException;
import pl.agh.edu.targi.common.NotFoundException;
import pl.agh.edu.targi.firma.RodzajUslugi;
import pl.agh.edu.targi.usluga.JednostkaMiary;

@WebMvcTest(ZamowienieUslugiController.class)
class ZamowienieUslugiControllerTest {

    private static final String ZAMOWIENIE_JSON = """
            {
              "dataZlozenia": "2027-04-01",
              "umowaId": 1,
              "pozycjaCennikaUslugId": 2,
              "ilosc": %s,
              "wykonawcaId": 4
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ZamowienieUslugiService service;

    private static ZamowienieUslugiResponse odpowiedz() {
        return new ZamowienieUslugiResponse(
                10L, "ZAM/2027/0010", LocalDate.of(2027, 4, 1), 1L, "UM/2027/0001",
                2L, "PRAD", "Przyłącze prądu", RodzajUslugi.MEDIA, JednostkaMiary.SZT,
                new BigDecimal("120.00"), false, new BigDecimal("3.00"), 4L, "Energa", null,
                new BigDecimal("360.00"));
    }

    @Test
    void get_bezFiltra_zwracaListeZamowien() throws Exception {
        when(service.findAll(null)).thenReturn(List.of(odpowiedz()));

        mockMvc.perform(get("/api/zamowienia-uslug"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].numer").value("ZAM/2027/0010"))
                .andExpect(jsonPath("$[0].kwota").value(360.00));
    }

    @Test
    void get_zParametremUmowaId_przekazujeFiltrDoSerwisu() throws Exception {
        when(service.findAll(1L)).thenReturn(List.of(odpowiedz()));

        mockMvc.perform(get("/api/zamowienia-uslug").param("umowaId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].umowaId").value(1));
        verify(service).findAll(1L);
    }

    @Test
    void getById_nieistniejaceZamowienie_zwraca404() throws Exception {
        when(service.findById(99L)).thenThrow(new NotFoundException("Zamówienie usługi", 99L));

        mockMvc.perform(get("/api/zamowienia-uslug/99"))
                .andExpect(status().isNotFound());
    }

    @Test
    void getById_cudzeZamowienie_zwraca403() throws Exception {
        when(service.findById(10L)).thenThrow(new ForbiddenException("Brak dostępu do zamówienia innego wykonawcy"));

        mockMvc.perform(get("/api/zamowienia-uslug/10"))
                .andExpect(status().isForbidden());
    }

    @Test
    void post_niedodatniaIlosc_zwraca400() throws Exception {
        mockMvc.perform(post("/api/zamowienia-uslug")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ZAMOWIENIE_JSON.formatted("0")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.szczegoly").value(hasItem(startsWith("ilosc: "))));
        verify(service, never()).create(any());
    }

    @Test
    void post_brakWykonawcy_zwraca400() throws Exception {
        mockMvc.perform(post("/api/zamowienia-uslug")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {
                                  "dataZlozenia": "2027-04-01",
                                  "umowaId": 1,
                                  "pozycjaCennikaUslugId": 2,
                                  "ilosc": 3
                                }
                                """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.szczegoly").value(hasItem(startsWith("wykonawcaId: "))));
        verify(service, never()).create(any());
    }

    @Test
    void post_poprawneDane_zwraca201() throws Exception {
        when(service.create(any(ZamowienieUslugiRequest.class))).thenReturn(odpowiedz());

        mockMvc.perform(post("/api/zamowienia-uslug")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ZAMOWIENIE_JSON.formatted("3")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.numer").value("ZAM/2027/0010"))
                .andExpect(jsonPath("$.kwota").value(360.00));
    }

    @Test
    void post_naruszenieRegulyBiznesowej_zwraca409() throws Exception {
        when(service.create(any(ZamowienieUslugiRequest.class)))
                .thenThrow(new BusinessRuleException(
                        "Aby zamówić usługę dodatkową, umowa musi zawierać zamówienie stoiska"));

        mockMvc.perform(post("/api/zamowienia-uslug")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(ZAMOWIENIE_JSON.formatted("3")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.komunikat")
                        .value("Aby zamówić usługę dodatkową, umowa musi zawierać zamówienie stoiska"));
    }

    @Test
    void delete_istniejaceZamowienie_zwraca204() throws Exception {
        mockMvc.perform(delete("/api/zamowienia-uslug/10"))
                .andExpect(status().isNoContent());
        verify(service).delete(10L);
    }
}
