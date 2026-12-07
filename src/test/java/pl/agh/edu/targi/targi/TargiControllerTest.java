package pl.agh.edu.targi.targi;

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

@WebMvcTest(TargiController.class)
class TargiControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private TargiService service;

    @Test
    void post_dataOdPoDataDo_zwraca400() throws Exception {
        String json = """
                {
                  "nazwa": "Targi Pracy 2027",
                  "dataOd": "2027-05-20",
                  "dataDo": "2027-05-10",
                  "biuroId": 1
                }
                """;

        mockMvc.perform(post("/api/targi")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isBadRequest());
        verify(service, never()).create(any());
    }

    @Test
    void post_poprawneDane_zwraca201() throws Exception {
        String json = """
                {
                  "nazwa": "Targi Pracy 2027",
                  "dataOd": "2027-05-10",
                  "dataDo": "2027-05-12",
                  "biuroId": 1
                }
                """;
        when(service.create(any(TargiRequest.class))).thenReturn(new TargiResponse(
                1L, "Targi Pracy 2027", LocalDate.of(2027, 5, 10), LocalDate.of(2027, 5, 12), 1L, "Biuro Targów"));

        mockMvc.perform(post("/api/targi")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.nazwa").value("Targi Pracy 2027"));
    }
}
