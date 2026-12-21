package pl.agh.edu.targi.csv;

import static org.hamcrest.Matchers.containsString;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import pl.agh.edu.targi.auth.AktualnyUzytkownik;
import pl.agh.edu.targi.auth.AutoryzacjaInterceptor;
import pl.agh.edu.targi.auth.UprawnieniaService;
import pl.agh.edu.targi.auth.WebMvcConfig;
import pl.agh.edu.targi.firma.DostawcaUslugRepository;

@WebMvcTest(CsvController.class)
@Import({WebMvcConfig.class, AktualnyUzytkownik.class, UprawnieniaService.class})
class CsvControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CsvSynchronizacjaService synchronizacjaService;

    @MockitoBean
    private DostawcaUslugRepository dostawcaUslugRepository;

    @Test
    void getZbior_zwracaPlikCsvZNaglowkiemAttachment() throws Exception {
        byte[] dane = "nip;nazwa\n1234567890;Softex\n".getBytes(StandardCharsets.UTF_8);
        when(synchronizacjaService.eksportujZbior("klienci")).thenReturn(dane);

        mockMvc.perform(get("/api/csv/klienci"))
                .andExpect(status().isOk())
                .andExpect(header().string("Content-Disposition", containsString("attachment")))
                .andExpect(header().string("Content-Disposition", containsString("klienci.csv")))
                .andExpect(content().bytes(dane));
    }

    @Test
    void postZbior_multipart_zwracaLiczbeDodanychIZaktualizowanych() throws Exception {
        MockMultipartFile plik = new MockMultipartFile(
                "plik", "klienci.csv", "text/csv", "nip;nazwa\n".getBytes(StandardCharsets.UTF_8));
        when(synchronizacjaService.importujZbior(eq("klienci"), any(), eq("klienci.csv")))
                .thenReturn(new CsvImportWynik("klienci", 3, 1));

        mockMvc.perform(multipart("/api/csv/klienci").file(plik))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.zbior").value("klienci"))
                .andExpect(jsonPath("$.dodane").value(3))
                .andExpect(jsonPath("$.zaktualizowane").value(1));
    }

    @Test
    void postZbior_bladWWierszu_zwraca400ZKomunikatemWiersza() throws Exception {
        MockMultipartFile plik = new MockMultipartFile(
                "plik", "klienci.csv", "text/csv", "bledne".getBytes(StandardCharsets.UTF_8));
        when(synchronizacjaService.importujZbior(eq("klienci"), any(), eq("klienci.csv")))
                .thenThrow(new CsvImportException("klienci.csv", 2, "błąd walidacji (nip musi składać się z 10 cyfr)"));

        mockMvc.perform(multipart("/api/csv/klienci").file(plik))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.komunikat")
                        .value("plik klienci.csv, wiersz 2: błąd walidacji (nip musi składać się z 10 cyfr)"));
    }

    @Test
    void postEksportIImportWszystko_wywolujeSerwis() throws Exception {
        when(synchronizacjaService.eksportujWszystko(Path.of("export")))
                .thenReturn(List.of("biura.csv", "klienci.csv"));
        when(synchronizacjaService.importujWszystko(Path.of("export")))
                .thenReturn(List.of(new CsvImportWynik("biura", 1, 0)));

        mockMvc.perform(post("/api/csv/eksport-wszystko"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.katalog").value("./export/"))
                .andExpect(jsonPath("$.pliki[0]").value("biura.csv"));

        mockMvc.perform(post("/api/csv/import-wszystko"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].zbior").value("biura"))
                .andExpect(jsonPath("$[0].dodane").value(1));
    }

    @Test
    void endpointyCsv_rolaKsiegowosc_zwracaja403() throws Exception {
        mockMvc.perform(get("/api/csv/klienci")
                        .header(AutoryzacjaInterceptor.NAGLOWEK_ROLA, "KSIEGOWOSC"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/csv/eksport-wszystko")
                        .header(AutoryzacjaInterceptor.NAGLOWEK_ROLA, "KSIEGOWOSC"))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/csv/import-wszystko")
                        .header(AutoryzacjaInterceptor.NAGLOWEK_ROLA, "KSIEGOWOSC"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(synchronizacjaService);
    }

    @Test
    void endpointyCsv_rolaDostawca_zwracaja403() throws Exception {
        when(dostawcaUslugRepository.existsById(5L)).thenReturn(true);

        mockMvc.perform(get("/api/csv/klienci")
                        .header(AutoryzacjaInterceptor.NAGLOWEK_ROLA, "DOSTAWCA")
                        .header(AutoryzacjaInterceptor.NAGLOWEK_DOSTAWCA_ID, "5"))
                .andExpect(status().isForbidden());

        verifyNoInteractions(synchronizacjaService);
    }
}
