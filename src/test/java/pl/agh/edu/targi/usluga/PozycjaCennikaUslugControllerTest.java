package pl.agh.edu.targi.usluga;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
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

@WebMvcTest(PozycjaCennikaUslugController.class)
class PozycjaCennikaUslugControllerTest {

    private static final String POZYCJA_JSON = """
            {
              "kod": "%s",
              "nazwa": "Przyłącze prądu",
              "rodzajUslugi": "MEDIA",
              "jednostka": "SZT",
              "cenaJednostkowa": %s,
              "wymagaZabudowyOrganizatora": false,
              "wymagaSzczegolow": false,
              "opisWymaganychSzczegolow": null
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PozycjaCennikaUslugService service;

    private static PozycjaCennikaUslugResponse response(Long id, String kod, String cena) {
        return new PozycjaCennikaUslugResponse(id, kod, "Przyłącze prądu", RodzajUslugi.MEDIA,
                JednostkaMiary.SZT, new BigDecimal(cena), false, false, null);
    }

    @Test
    void get_bezFiltrow_zwracaListePozycji() throws Exception {
        when(service.findAll(null, null)).thenReturn(List.of(response(1L, "PRAD", "250.00")));

        mockMvc.perform(get("/api/cennik-uslug"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].kod").value("PRAD"))
                .andExpect(jsonPath("$[0].jednostka").value("SZT"))
                .andExpect(jsonPath("$[0].cenaJednostkowa").value(250.00));
    }

    @Test
    void get_zFiltrami_przekazujeParametryDoSerwisu() throws Exception {
        when(service.findAll(RodzajUslugi.PLASTYK, true)).thenReturn(List.of(
                new PozycjaCennikaUslugResponse(4L, "FRYZ", "Fryz z nazwą firmy", RodzajUslugi.PLASTYK,
                        JednostkaMiary.M2, new BigDecimal("120.00"), true, false, null)));

        mockMvc.perform(get("/api/cennik-uslug")
                        .param("rodzajUslugi", "PLASTYK")
                        .param("wymagaZabudowy", "true"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].kod").value("FRYZ"))
                .andExpect(jsonPath("$[0].wymagaZabudowyOrganizatora").value(true));
        verify(service).findAll(RodzajUslugi.PLASTYK, true);
    }

    @Test
    void get_nieistniejaceId_zwraca404() throws Exception {
        when(service.findById(99L)).thenThrow(new NotFoundException("Pozycja cennika usług", 99L));

        mockMvc.perform(get("/api/cennik-uslug/99"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.komunikat").value("Nie znaleziono: Pozycja cennika usług o id 99"));
    }

    @Test
    void post_poprawneDane_zwraca201() throws Exception {
        when(service.create(any(PozycjaCennikaUslugRequest.class))).thenReturn(response(1L, "PRAD", "250.00"));

        mockMvc.perform(post("/api/cennik-uslug")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(POZYCJA_JSON.formatted("PRAD", "250.00")))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.kod").value("PRAD"));
    }

    @Test
    void post_pustyKod_zwraca400() throws Exception {
        mockMvc.perform(post("/api/cennik-uslug")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(POZYCJA_JSON.formatted("", "250.00")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.szczegoly").value(hasItem(startsWith("kod: "))));
        verify(service, never()).create(any());
    }

    @Test
    void post_niedodatniaCena_zwraca400() throws Exception {
        mockMvc.perform(post("/api/cennik-uslug")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(POZYCJA_JSON.formatted("PRAD", "0")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.szczegoly").value(hasItem(startsWith("cenaJednostkowa: "))));
        verify(service, never()).create(any());
    }

    @Test
    void post_duplikatKodu_zwraca409() throws Exception {
        when(service.create(any(PozycjaCennikaUslugRequest.class)))
                .thenThrow(new BusinessRuleException("Pozycja cennika usług o kodzie PRAD już istnieje"));

        mockMvc.perform(post("/api/cennik-uslug")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(POZYCJA_JSON.formatted("PRAD", "250.00")))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.komunikat").value("Pozycja cennika usług o kodzie PRAD już istnieje"));
    }

    @Test
    void post_nieznanaJednostka_zwraca400() throws Exception {
        String json = """
                {
                  "kod": "PRAD",
                  "nazwa": "Przyłącze prądu",
                  "rodzajUslugi": "MEDIA",
                  "jednostka": "TONA",
                  "cenaJednostkowa": 250.00,
                  "wymagaZabudowyOrganizatora": false,
                  "wymagaSzczegolow": false
                }
                """;

        mockMvc.perform(post("/api/cennik-uslug")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest());
        verify(service, never()).create(any());
    }

    @Test
    void put_poprawneDane_zwraca200() throws Exception {
        when(service.update(eq(1L), any(PozycjaCennikaUslugRequest.class)))
                .thenReturn(response(1L, "PRAD", "319.99"));

        mockMvc.perform(put("/api/cennik-uslug/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(POZYCJA_JSON.formatted("PRAD", "319.994")))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.cenaJednostkowa").value(319.99));
    }

    @Test
    void delete_istniejacaPozycja_zwraca204() throws Exception {
        mockMvc.perform(delete("/api/cennik-uslug/1"))
                .andExpect(status().isNoContent());
        verify(service).delete(1L);
    }

    @Test
    void delete_brakUprawnien_zwraca403() throws Exception {
        doThrow(new ForbiddenException("Operacja dozwolona wyłącznie dla roli BIURO"))
                .when(service).delete(1L);

        mockMvc.perform(delete("/api/cennik-uslug/1"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.komunikat").value("Operacja dozwolona wyłącznie dla roli BIURO"));
    }
}