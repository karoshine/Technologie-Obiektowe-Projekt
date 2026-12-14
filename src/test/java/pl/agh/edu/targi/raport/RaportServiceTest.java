package pl.agh.edu.targi.raport;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.test.util.ReflectionTestUtils;
import pl.agh.edu.targi.cennik.PozycjaCennika;
import pl.agh.edu.targi.cennik.Strefa;
import pl.agh.edu.targi.cennik.TypStoiska;
import pl.agh.edu.targi.firma.Adres;
import pl.agh.edu.targi.firma.BiuroTargow;
import pl.agh.edu.targi.firma.FirmaKlient;
import pl.agh.edu.targi.targi.Targi;
import pl.agh.edu.targi.umowa.Umowa;
import pl.agh.edu.targi.umowa.UmowaRepository;
import pl.agh.edu.targi.zamowienie.ZamowienieStoiska;

@ExtendWith(MockitoExtension.class)
class RaportServiceTest {

    @Mock
    private UmowaRepository umowaRepository;

    private RaportService service;

    @BeforeEach
    void setUp() {
        service = new RaportService(umowaRepository);
    }

    private static Umowa umowa(String numer, String nazwaKlienta) {
        Adres adres = new Adres("ul. Długa 1", "30-001", "Kraków");
        FirmaKlient klient = new FirmaKlient(nazwaKlienta, "1234567890", adres, "Jan Nowak", "hr@firma.pl", "IT");
        BiuroTargow biuro = new BiuroTargow("Biuro Targów", "9876543210", adres, "Anna Kowalska", "biuro@targi.pl");
        Targi targi = new Targi("Targi Pracy 2027", LocalDate.of(2027, 5, 10), LocalDate.of(2027, 5, 12), biuro);
        return new Umowa(numer, LocalDate.of(2027, 3, 1), klient, biuro, targi);
    }

    @Test
    void raportUmow_umowaZDwomaZamowieniami_sumujePowierzchnieIKwote() {
        Umowa umowa = umowa("UM/2027/0001", "Softex");
        PozycjaCennika p1 = new PozycjaCennika(TypStoiska.STOISKO_ZABUDOWANE_PRZEZ_ORGANIZATORA,
                Strefa.PAWILON_CENTRALNY, new BigDecimal("600.00"));
        PozycjaCennika p2 = new PozycjaCennika(TypStoiska.POWIERZCHNIA_POD_WLASNA_ZABUDOWE,
                Strefa.PAWILON_BOCZNY, new BigDecimal("400.00"));
        ZamowienieStoiska z1 = new ZamowienieStoiska("ZAM/2027/0001", LocalDate.of(2027, 3, 5), umowa,
                new BigDecimal("14.00"), p1, null);
        ZamowienieStoiska z2 = new ZamowienieStoiska("ZAM/2027/0002", LocalDate.of(2027, 3, 6), umowa,
                new BigDecimal("10.00"), p2, null);
        ReflectionTestUtils.setField(umowa, "zamowienia", List.of(z1, z2));

        when(umowaRepository.findAll(Sort.by("numer"))).thenReturn(List.of(umowa));

        List<UmowaRaportDto> raport = service.raportUmow();

        assertThat(raport).hasSize(1);
        UmowaRaportDto wiersz = raport.getFirst();
        assertThat(wiersz.numerUmowy()).isEqualTo("UM/2027/0001");
        assertThat(wiersz.klient()).isEqualTo("Softex");
        assertThat(wiersz.powierzchniaM2()).isEqualByComparingTo("24.00");
        assertThat(wiersz.kwota()).isEqualByComparingTo("12400.00");
    }

    @Test
    void raportUmow_umowaBezZamowien_zwracaZero() {
        Umowa umowa = umowa("UM/2027/0002", "FinCorp");
        when(umowaRepository.findAll(Sort.by("numer"))).thenReturn(List.of(umowa));

        List<UmowaRaportDto> raport = service.raportUmow();

        assertThat(raport).hasSize(1);
        assertThat(raport.getFirst().powierzchniaM2()).isEqualByComparingTo("0.00");
        assertThat(raport.getFirst().kwota()).isEqualByComparingTo("0.00");
    }

    @Test
    void opis_formatujeZdanieWPolskiejLokalizacji() {
        UmowaRaportDto wiersz = new UmowaRaportDto("UM/2027/0001", "Softex",
                new BigDecimal("24.00"), new BigDecimal("14400.00"));

        assertThat(wiersz.opis())
                .isEqualTo("Umowa UM/2027/0001 zawarta z Softex na 24 m² za kwotę 14 400,00 zł.");
    }

    @Test
    void opis_powierzchniaUlamkowa_formatujeZPrzecinkiem() {
        UmowaRaportDto wiersz = new UmowaRaportDto("UM/2027/0003", "BioLab",
                new BigDecimal("12.50"), new BigDecimal("7500.50"));

        assertThat(wiersz.opis())
                .isEqualTo("Umowa UM/2027/0003 zawarta z BioLab na 12,5 m² za kwotę 7 500,50 zł.");
    }
}
