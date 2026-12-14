package pl.agh.edu.targi.csv;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Path;
import java.util.List;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;
import pl.agh.edu.targi.common.ErrorResponse;

@RestController
@RequestMapping("/api/csv")
public class CsvController {

    private static final Path KATALOG_EKSPORTU = Path.of("export");
    private static final MediaType CSV_UTF8 = MediaType.parseMediaType("text/csv;charset=UTF-8");

    private final CsvSynchronizacjaService synchronizacjaService;

    public CsvController(CsvSynchronizacjaService synchronizacjaService) {
        this.synchronizacjaService = synchronizacjaService;
    }

    @GetMapping("/{zbior}")
    public ResponseEntity<byte[]> pobierzZbior(@PathVariable String zbior) {
        byte[] zawartosc = synchronizacjaService.eksportujZbior(zbior);
        HttpHeaders naglowki = new HttpHeaders();
        naglowki.setContentType(CSV_UTF8);
        naglowki.setContentDisposition(ContentDisposition.attachment().filename(zbior + ".csv").build());
        return new ResponseEntity<>(zawartosc, naglowki, HttpStatus.OK);
    }

    @PostMapping(value = "/{zbior}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public CsvImportWynik wgrajZbior(@PathVariable String zbior, @RequestParam("plik") MultipartFile plik) {
        String nazwaPliku = (plik.getOriginalFilename() == null || plik.getOriginalFilename().isBlank())
                ? zbior + ".csv"
                : plik.getOriginalFilename();
        try (InputStream wejscie = plik.getInputStream()) {
            return synchronizacjaService.importujZbior(zbior, wejscie, nazwaPliku);
        } catch (IOException ex) {
            throw new CsvImportException(nazwaPliku, 1, "błąd odczytu przesłanego pliku", ex);
        }
    }

    @PostMapping("/eksport-wszystko")
    public CsvEksportWszystkoResponse eksportujWszystko() {
        List<String> pliki = synchronizacjaService.eksportujWszystko(KATALOG_EKSPORTU);
        return new CsvEksportWszystkoResponse("./export/", pliki);
    }

    @PostMapping("/import-wszystko")
    public List<CsvImportWynik> importujWszystko() {
        return synchronizacjaService.importujWszystko(KATALOG_EKSPORTU);
    }

    @ExceptionHandler(CsvImportException.class)
    @ResponseStatus(HttpStatus.BAD_REQUEST)
    public ErrorResponse handleCsvImportException(CsvImportException ex) {
        return ErrorResponse.of(HttpStatus.BAD_REQUEST.value(), ex.getMessage());
    }
}
