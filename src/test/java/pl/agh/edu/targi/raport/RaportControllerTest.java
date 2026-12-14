package pl.agh.edu.targi.raport;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest({RaportApiController.class, RaportWebController.class})
class RaportControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private RaportService raportService;

    @Test
    void getApiRaportUmowy_zwracaJsonZWierszami() throws Exception {
        when(raportService.raportUmow()).thenReturn(List.of(
                new UmowaRaportDto("UM/2027/0001", "Softex", new BigDecimal("24.00"), new BigDecimal("14400.00"))));

        mockMvc.perform(get("/api/raporty/umowy"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].numerUmowy").value("UM/2027/0001"))
                .andExpect(jsonPath("$[0].klient").value("Softex"))
                .andExpect(jsonPath("$[0].powierzchniaM2").value(24.00))
                .andExpect(jsonPath("$[0].kwota").value(14400.00));
    }

    @Test
    void getHtmlRaportUmowy_renderujeTabeleWierszSumyIOpisy() throws Exception {
        when(raportService.raportUmow()).thenReturn(List.of(
                new UmowaRaportDto("UM/2027/0001", "Softex", new BigDecimal("24.00"), new BigDecimal("14400.00")),
                new UmowaRaportDto("UM/2027/0002", "FinCorp", new BigDecimal("10.00"), new BigDecimal("4000.00"))));

        mockMvc.perform(get("/raport/umowy"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Numer umowy")))
                .andExpect(content().string(containsString("Powierzchnia [m²]")))
                .andExpect(content().string(containsString("Kwota [zł]")))
                .andExpect(content().string(containsString("18 400,00")))
                .andExpect(content().string(containsString(
                        "Umowa UM/2027/0001 zawarta z Softex na 24 m² za kwotę 14 400,00 zł.")));
    }
}
