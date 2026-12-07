package pl.agh.edu.targi.naleznosc;

import static org.hamcrest.Matchers.hasItem;
import static org.hamcrest.Matchers.startsWith;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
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

@WebMvcTest(NaleznoscController.class)
class NaleznoscControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private NaleznoscService service;

    @Test
    void get_zFiltremStatusu_przekazujeParametrDoSerwisu() throws Exception {
        when(service.findAll(StatusNaleznosci.NIEOPLACONA)).thenReturn(List.of(
                new NaleznoscResponse(1L, 10L, "ZAM/2027/0001", new BigDecimal("14400.00"),
                        LocalDate.of(2027, 4, 15), StatusNaleznosci.NIEOPLACONA, null)));

        mockMvc.perform(get("/api/naleznosci").param("status", "NIEOPLACONA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].numerZamowienia").value("ZAM/2027/0001"))
                .andExpect(jsonPath("$[0].status").value("NIEOPLACONA"));
    }

    @Test
    void patchOplac_juzOplacona_zwraca409() throws Exception {
        when(service.oplac(1L)).thenThrow(new BusinessRuleException("Należność o id 1 jest już opłacona"));

        mockMvc.perform(patch("/api/naleznosci/1/oplac"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.komunikat").value("Należność o id 1 jest już opłacona"));
    }

    @Test
    void patchTermin_brakTerminu_zwraca400() throws Exception {
        mockMvc.perform(patch("/api/naleznosci/1/termin")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.szczegoly").value(hasItem(startsWith("terminPlatnosci: "))));
        verify(service, never()).zmienTermin(any(), any());
    }
}
