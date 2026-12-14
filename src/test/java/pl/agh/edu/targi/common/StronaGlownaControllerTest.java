package pl.agh.edu.targi.common;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(StronaGlownaController.class)
class StronaGlownaControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void getStronaGlowna_zwracaStroneZLinkamiDoRaportuSwaggeraIKonsoliH2() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("Targi pracy")))
                .andExpect(content().string(containsString("href=\"/raport/umowy\"")))
                .andExpect(content().string(containsString("href=\"/api/raporty/umowy\"")))
                .andExpect(content().string(containsString("href=\"/swagger-ui.html\"")))
                .andExpect(content().string(containsString("href=\"/h2-console\"")));
    }

    @Test
    void getStronaGlowna_zawieraLinkiDoPobieraniaWszystkichZbiorowCsv() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("href=\"/api/csv/biura\"")))
                .andExpect(content().string(containsString("href=\"/api/csv/klienci\"")))
                .andExpect(content().string(containsString("href=\"/api/csv/dostawcy\"")))
                .andExpect(content().string(containsString("href=\"/api/csv/cennik\"")))
                .andExpect(content().string(containsString("href=\"/api/csv/targi\"")))
                .andExpect(content().string(containsString("href=\"/api/csv/umowy\"")))
                .andExpect(content().string(containsString("href=\"/api/csv/zamowienia-stoisk\"")))
                .andExpect(content().string(containsString("href=\"/api/csv/naleznosci\"")));
    }

    @Test
    void getStronaGlowna_zawieraLinkDoPaneluUzytkownika() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("href=\"/app.html\"")));
    }

    @Test
    void getPanelUzytkownika_zwracaStatycznaStroneZeSkryptemIStylami() throws Exception {
        mockMvc.perform(get("/app.html"))
                .andExpect(status().isOk())
                .andExpect(content().string(containsString("src=\"app.js\"")))
                .andExpect(content().string(containsString("href=\"app.css\"")));
    }
}
