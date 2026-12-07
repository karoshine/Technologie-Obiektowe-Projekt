package pl.agh.edu.targi.csv;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import pl.agh.edu.targi.cennik.PozycjaCennikaRepository;
import pl.agh.edu.targi.firma.FirmaRepository;
import pl.agh.edu.targi.naleznosc.Naleznosc;
import pl.agh.edu.targi.naleznosc.NaleznoscRepository;
import pl.agh.edu.targi.naleznosc.StatusNaleznosci;
import pl.agh.edu.targi.raport.RaportService;
import pl.agh.edu.targi.raport.UmowaRaportDto;
import pl.agh.edu.targi.targi.TargiRepository;
import pl.agh.edu.targi.umowa.UmowaRepository;
import pl.agh.edu.targi.zamowienie.NumerZamowieniaGenerator;
import pl.agh.edu.targi.zamowienie.ZamowienieStoiskaRepository;

@SpringBootTest
class CsvImportTest {

    @Autowired
    private CsvSynchronizacjaService synchronizacjaService;

    @Autowired
    private FirmaRepository firmaRepository;

    @Autowired
    private PozycjaCennikaRepository cennikRepository;

    @Autowired
    private TargiRepository targiRepository;

    @Autowired
    private UmowaRepository umowaRepository;

    @Autowired
    private ZamowienieStoiskaRepository zamowienieStoiskaRepository;

    @Autowired
    private NaleznoscRepository naleznoscRepository;

    @Autowired
    private NumerZamowieniaGenerator numerZamowieniaGenerator;

    @Autowired
    private RaportService raportService;

    @BeforeEach
    void wyczyscBaze() {
        naleznoscRepository.deleteAll();
        zamowienieStoiskaRepository.deleteAll();
        umowaRepository.deleteAll();
        targiRepository.deleteAll();
        cennikRepository.deleteAll();
        firmaRepository.deleteAll();
    }

    @Test
    void importujWszystko_poprawnePlikiZTestResources_wczytujeWszystkieZbioryIZachowujeNumery() throws Exception {
        Path katalogCsv = Path.of(getClass().getClassLoader().getResource("csv").toURI());

        List<CsvImportWynik> wyniki = synchronizacjaService.importujWszystko(katalogCsv);

        assertThat(wyniki).hasSize(8);
        assertThat(firmaRepository.count()).isEqualTo(4);
        assertThat(cennikRepository.count()).isEqualTo(2);
        assertThat(targiRepository.count()).isEqualTo(1);
        assertThat(umowaRepository.count()).isEqualTo(2);
        assertThat(zamowienieStoiskaRepository.count()).isEqualTo(2);
        assertThat(naleznoscRepository.count()).isEqualTo(2);

        Naleznosc oplacona = naleznoscRepository.findByZamowienieNumer("ZAM/2027/0001").orElseThrow();
        assertThat(oplacona.getStatus()).isEqualTo(StatusNaleznosci.OPLACONA);
        assertThat(oplacona.getDataOplaty()).isEqualTo(LocalDate.of(2027, 3, 20));

        assertThat(numerZamowieniaGenerator.nastepnyNumer(LocalDate.of(2027, 4, 1)))
                .isEqualTo("ZAM/2027/0006");

        List<UmowaRaportDto> raport = raportService.raportUmow();
        assertThat(raport).hasSize(2);
        assertThat(raport.get(0).kwota()).isEqualByComparingTo("14400.00");
        assertThat(raport.get(1).kwota()).isEqualByComparingTo("4000.00");
    }

    @Test
    void eksportIImportWszystko_zachowujeIdentycznyRaportIOslugujeUpsert(@TempDir Path katalogEksportu)
            throws Exception {
        Path katalogCsv = Path.of(getClass().getClassLoader().getResource("csv").toURI());
        synchronizacjaService.importujWszystko(katalogCsv);
        List<UmowaRaportDto> raportPrzed = raportService.raportUmow();

        synchronizacjaService.eksportujWszystko(katalogEksportu);

        List<CsvImportWynik> ponownyImport = synchronizacjaService.importujWszystko(katalogEksportu);
        assertThat(ponownyImport).allSatisfy(w -> assertThat(w.dodane()).isZero());
        assertThat(raportService.raportUmow()).isEqualTo(raportPrzed);
    }

    @Test
    void importujWszystko_bladWWierszuPozniejszegoPliku_cofaCalyImportIPodajeNumerWiersza(@TempDir Path katalog)
            throws Exception {
        Path katalogWzorcowy = Path.of(getClass().getClassLoader().getResource("csv").toURI());
        for (String zbior : synchronizacjaService.dostepneZbiory()) {
            Files.copy(katalogWzorcowy.resolve(zbior + ".csv"), katalog.resolve(zbior + ".csv"));
        }

        String bledneZamowienia = """
                numer;dataZlozenia;numerUmowy;typStoiska;strefa;powierzchniaM2;nipWykonawcy
                ZAM/2027/0001;2027-03-10;UM/2027/0001;STOISKO_ZABUDOWANE_PRZEZ_ORGANIZATORA;PAWILON_CENTRALNY;24.00;5556667778
                ZAM/2027/0002;2027-03-12;UM/2027/0002;STOISKO_ZABUDOWANE_PRZEZ_ORGANIZATORA;PAWILON_CENTRALNY;10.00;
                """;
        Files.writeString(katalog.resolve("zamowienia-stoisk.csv"), bledneZamowienia, StandardCharsets.UTF_8);

        assertThatThrownBy(() -> synchronizacjaService.importujWszystko(katalog))
                .isInstanceOf(CsvImportException.class)
                .hasMessageStartingWith("plik zamowienia-stoisk.csv, wiersz 3:");

        assertThat(firmaRepository.count()).isZero();
        assertThat(cennikRepository.count()).isZero();
        assertThat(targiRepository.count()).isZero();
        assertThat(umowaRepository.count()).isZero();
        assertThat(zamowienieStoiskaRepository.count()).isZero();
        assertThat(naleznoscRepository.count()).isZero();
    }
}
