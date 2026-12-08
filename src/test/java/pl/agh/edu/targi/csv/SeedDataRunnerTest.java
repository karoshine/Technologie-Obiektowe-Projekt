package pl.agh.edu.targi.csv;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import pl.agh.edu.targi.cennik.PozycjaCennikaRepository;
import pl.agh.edu.targi.firma.BiuroTargowRepository;
import pl.agh.edu.targi.firma.DostawcaUslugRepository;
import pl.agh.edu.targi.firma.FirmaKlientRepository;
import pl.agh.edu.targi.firma.FirmaRepository;
import pl.agh.edu.targi.naleznosc.NaleznoscRepository;
import pl.agh.edu.targi.naleznosc.StatusNaleznosci;
import pl.agh.edu.targi.targi.TargiRepository;
import pl.agh.edu.targi.umowa.UmowaRepository;
import pl.agh.edu.targi.zamowienie.ZamowienieStoiskaRepository;

@SpringBootTest
class SeedDataRunnerTest {

    @Autowired
    private CsvSynchronizacjaService synchronizacjaService;

    @Autowired
    private FirmaRepository firmaRepository;

    @Autowired
    private BiuroTargowRepository biuroRepository;

    @Autowired
    private FirmaKlientRepository klientRepository;

    @Autowired
    private DostawcaUslugRepository dostawcaRepository;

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
    void zaladujJesliPustaBaza_wczytujeKompletDanychPrzykladowychINieNadpisujeNiepustejBazy() {
        SeedDataRunner runner = new SeedDataRunner(firmaRepository, synchronizacjaService);

        boolean pierwszeUruchomienie = runner.zaladujJesliPustaBaza();
        boolean drugieUruchomienie = runner.zaladujJesliPustaBaza();

        assertThat(pierwszeUruchomienie).isTrue();
        assertThat(drugieUruchomienie).isFalse();
        assertThat(biuroRepository.count()).isEqualTo(1);
        assertThat(klientRepository.count()).isEqualTo(5);
        assertThat(dostawcaRepository.count()).isEqualTo(2);
        assertThat(cennikRepository.count()).isEqualTo(6);
        assertThat(targiRepository.count()).isEqualTo(2);
        assertThat(umowaRepository.count()).isEqualTo(4);
        assertThat(zamowienieStoiskaRepository.count()).isEqualTo(6);
        assertThat(naleznoscRepository.findByStatus(StatusNaleznosci.OPLACONA)).hasSize(3);
        assertThat(naleznoscRepository.findByStatus(StatusNaleznosci.NIEOPLACONA)).hasSize(3);
    }
}
