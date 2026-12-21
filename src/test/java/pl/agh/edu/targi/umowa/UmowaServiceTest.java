package pl.agh.edu.targi.umowa;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.LocalDate;
import java.util.Optional;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import pl.agh.edu.targi.auth.AktualnyUzytkownik;
import pl.agh.edu.targi.auth.KontekstUzytkownika;
import pl.agh.edu.targi.auth.RolaUzytkownika;
import pl.agh.edu.targi.auth.UprawnieniaService;
import pl.agh.edu.targi.common.BusinessRuleException;
import pl.agh.edu.targi.common.ForbiddenException;
import pl.agh.edu.targi.common.NotFoundException;
import pl.agh.edu.targi.firma.Adres;
import pl.agh.edu.targi.firma.BiuroTargow;
import pl.agh.edu.targi.firma.BiuroTargowRepository;
import pl.agh.edu.targi.firma.FirmaKlient;
import pl.agh.edu.targi.firma.FirmaKlientRepository;
import pl.agh.edu.targi.targi.Targi;
import pl.agh.edu.targi.targi.TargiRepository;
import pl.agh.edu.targi.zamowienie.ZamowienieRepository;

@ExtendWith(MockitoExtension.class)
class UmowaServiceTest {

    private static final LocalDate DATA_ZAWARCIA = LocalDate.of(2027, 3, 1);

    @Mock
    private UmowaRepository umowaRepository;

    @Mock
    private FirmaKlientRepository klientRepository;

    @Mock
    private BiuroTargowRepository biuroRepository;

    @Mock
    private TargiRepository targiRepository;

    @Mock
    private ZamowienieRepository zamowienieRepository;

    @Mock
    private NumerUmowyGenerator numerGenerator;

    private AktualnyUzytkownik aktualnyUzytkownik;
    private UmowaService service;

    @BeforeEach
    void setUp() {
        aktualnyUzytkownik = new AktualnyUzytkownik();
        service = new UmowaService(
                umowaRepository,
                klientRepository,
                biuroRepository,
                targiRepository,
                zamowienieRepository,
                numerGenerator,
                new UprawnieniaService(aktualnyUzytkownik));
    }

    @AfterEach
    void tearDown() {
        aktualnyUzytkownik.wyczysc();
    }

    private static FirmaKlient klient(Long id) {
        Adres adres = new Adres("ul. Długa 1", "30-001", "Kraków");
        FirmaKlient klient = new FirmaKlient("Softex", "1234567890", adres, "Jan Nowak", "hr@softex.pl", "IT");
        ReflectionTestUtils.setField(klient, "id", id);
        return klient;
    }

    private static BiuroTargow biuro(Long id, String nip) {
        Adres adres = new Adres("ul. Reymonta 19", "30-059", "Kraków");
        BiuroTargow biuro = new BiuroTargow("Biuro " + id, nip, adres, "Anna Kowalska", "biuro@targi.pl");
        ReflectionTestUtils.setField(biuro, "id", id);
        return biuro;
    }

    private static Targi targi(Long id, BiuroTargow biuro) {
        Targi targi = new Targi("Targi Pracy 2027", LocalDate.of(2027, 5, 10), LocalDate.of(2027, 5, 12), biuro);
        ReflectionTestUtils.setField(targi, "id", id);
        return targi;
    }

    @Test
    void create_nieistniejacyKlient_rzucaNotFoundException() {
        when(klientRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.create(new UmowaRequest(DATA_ZAWARCIA, 99L, 2L, 3L)))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Nie znaleziono: Klient o id 99");
        verify(umowaRepository, never()).save(any());
    }

    @Test
    void create_targiInnegoBiura_rzucaBusinessRuleException() {
        FirmaKlient klient = klient(1L);
        BiuroTargow biuroUmowy = biuro(2L, "1111111111");
        BiuroTargow inneBiuro = biuro(3L, "2222222222");
        Targi targi = targi(4L, inneBiuro);

        when(klientRepository.findById(1L)).thenReturn(Optional.of(klient));
        when(biuroRepository.findById(2L)).thenReturn(Optional.of(biuroUmowy));
        when(targiRepository.findById(4L)).thenReturn(Optional.of(targi));

        assertThatThrownBy(() -> service.create(new UmowaRequest(DATA_ZAWARCIA, 1L, 2L, 4L)))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("tego samego biura");
        verify(umowaRepository, never()).save(any());
    }

    @Test
    void create_poprawneDane_nadajeNumerIZapisujeUmowe() {
        FirmaKlient klient = klient(1L);
        BiuroTargow biuro = biuro(2L, "9876543210");
        Targi targi = targi(3L, biuro);

        when(klientRepository.findById(1L)).thenReturn(Optional.of(klient));
        when(biuroRepository.findById(2L)).thenReturn(Optional.of(biuro));
        when(targiRepository.findById(3L)).thenReturn(Optional.of(targi));
        when(numerGenerator.nastepnyNumer(DATA_ZAWARCIA)).thenReturn("UM/2027/0001");
        when(umowaRepository.save(any(Umowa.class))).thenAnswer(wywolanie -> {
            Umowa u = wywolanie.getArgument(0);
            ReflectionTestUtils.setField(u, "id", 10L);
            return u;
        });

        UmowaResponse wynik = service.create(new UmowaRequest(DATA_ZAWARCIA, 1L, 2L, 3L));

        assertThat(wynik.id()).isEqualTo(10L);
        assertThat(wynik.numer()).isEqualTo("UM/2027/0001");
        assertThat(wynik.nazwaKlienta()).isEqualTo("Softex");
        assertThat(wynik.nazwaTargow()).isEqualTo("Targi Pracy 2027");
    }

    @Test
    void update_poprawneDane_nieZmieniaNumeruUmowy() {
        FirmaKlient klient = klient(1L);
        BiuroTargow biuro = biuro(2L, "9876543210");
        Targi targi = targi(3L, biuro);
        Umowa istniejaca = new Umowa("UM/2027/0001", DATA_ZAWARCIA, klient, biuro, targi);
        ReflectionTestUtils.setField(istniejaca, "id", 10L);
        LocalDate nowaData = LocalDate.of(2028, 1, 15);

        when(umowaRepository.findById(10L)).thenReturn(Optional.of(istniejaca));
        when(klientRepository.findById(1L)).thenReturn(Optional.of(klient));
        when(biuroRepository.findById(2L)).thenReturn(Optional.of(biuro));
        when(targiRepository.findById(3L)).thenReturn(Optional.of(targi));

        UmowaResponse wynik = service.update(10L, new UmowaRequest(nowaData, 1L, 2L, 3L));

        assertThat(wynik.numer()).isEqualTo("UM/2027/0001");
        assertThat(wynik.dataZawarcia()).isEqualTo(nowaData);
        verify(numerGenerator, never()).nastepnyNumer(any());
    }

    @Test
    void delete_umowaZZamowieniami_rzucaBusinessRuleException() {
        BiuroTargow biuro = biuro(2L, "9876543210");
        Umowa istniejaca = new Umowa("UM/2027/0001", DATA_ZAWARCIA, klient(1L), biuro, targi(3L, biuro));
        ReflectionTestUtils.setField(istniejaca, "id", 10L);

        when(umowaRepository.findById(10L)).thenReturn(Optional.of(istniejaca));
        when(zamowienieRepository.existsByUmowaId(10L)).thenReturn(true);

        assertThatThrownBy(() -> service.delete(10L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("zamówienia");
        verify(umowaRepository, never()).delete(any());
    }

    @Test
    void delete_umowaBezZamowien_usuwaUmowe() {
        BiuroTargow biuro = biuro(2L, "9876543210");
        Umowa istniejaca = new Umowa("UM/2027/0001", DATA_ZAWARCIA, klient(1L), biuro, targi(3L, biuro));
        ReflectionTestUtils.setField(istniejaca, "id", 10L);

        when(umowaRepository.findById(10L)).thenReturn(Optional.of(istniejaca));
        when(zamowienieRepository.existsByUmowaId(10L)).thenReturn(false);

        service.delete(10L);

        verify(umowaRepository).delete(istniejaca);
    }

    @Test
    void zapis_rolaKsiegowosc_rzucaForbiddenException() {
        aktualnyUzytkownik.ustaw(new KontekstUzytkownika(RolaUzytkownika.KSIEGOWOSC, null));
        UmowaRequest request = new UmowaRequest(DATA_ZAWARCIA, 1L, 2L, 3L);

        assertThatThrownBy(() -> service.create(request))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> service.update(10L, request))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> service.delete(10L))
                .isInstanceOf(ForbiddenException.class);
        verify(umowaRepository, never()).save(any());
        verify(umowaRepository, never()).delete(any());
    }

    @Test
    void zapis_rolaDostawca_rzucaForbiddenException() {
        aktualnyUzytkownik.ustaw(new KontekstUzytkownika(RolaUzytkownika.DOSTAWCA, 4L));

        assertThatThrownBy(() -> service.create(new UmowaRequest(DATA_ZAWARCIA, 1L, 2L, 3L)))
                .isInstanceOf(ForbiddenException.class);
        verify(umowaRepository, never()).save(any());
    }
}
