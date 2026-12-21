package pl.agh.edu.targi.zamowienie;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import pl.agh.edu.targi.firma.RodzajUslugi;
import pl.agh.edu.targi.naleznosc.StatusNaleznosci;

@WebMvcTest(ZamowienieZbiorczeController.class)
class ZamowienieZbiorczeControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ZamowienieZbiorczeService service;

    private static List<ZamowienieZbiorczeResponse> zamowienia() {
        return List.of(
                new ZamowienieZbiorczeResponse(1L, "ZAM/2027/0001", "STOISKO", LocalDate.of(2027, 4, 1), 1L,
                        "UM/2027/0001", "Softex", "Stoisko, 24 m2", 3L, "ExpoBud", null,
                        new BigDecimal("14400.00"), StatusNaleznosci.OPLACONA),
                new ZamowienieZbiorczeResponse(2L, "ZAM/2027/0002", "USLUGA", LocalDate.of(2027, 4, 2), 1L,
                        "UM/2027/0001", "Softex", "Przyłącze prądu, 3 SZT", 4L, "Energa", RodzajUslugi.MEDIA,
                        new BigDecimal("360.00"), StatusNaleznosci.NIEOPLACONA));
    }

    @Test
    void get_bezFiltra_zwracaZamowieniaObuTypow() throws Exception {
        when(service.findAll(null)).thenReturn(zamowienia());

        mockMvc.perform(get("/api/zamowienia"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].typ").value("STOISKO"))
                .andExpect(jsonPath("$[1].typ").value("USLUGA"))
                .andExpect(jsonPath("$[1].rodzajUslugi").value("MEDIA"))
                .andExpect(jsonPath("$[1].statusNaleznosci").value("NIEOPLACONA"));
    }

    @Test
    void get_zParametremUmowaId_przekazujeFiltrDoSerwisu() throws Exception {
        when(service.findAll(1L)).thenReturn(zamowienia());

        mockMvc.perform(get("/api/zamowienia").param("umowaId", "1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].umowaId").value(1));
        verify(service).findAll(1L);
    }
}
