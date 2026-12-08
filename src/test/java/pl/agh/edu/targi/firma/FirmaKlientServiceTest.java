package pl.agh.edu.targi.firma;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;
import pl.agh.edu.targi.common.BusinessRuleException;
import pl.agh.edu.targi.common.NotFoundException;
import pl.agh.edu.targi.umowa.UmowaRepository;

@ExtendWith(MockitoExtension.class)
class FirmaKlientServiceTest {

    private static final AdresDto ADRES = new AdresDto("ul. Długa 1", "30-001", "Kraków");

    @Mock
    private FirmaKlientRepository klientRepository;

    @Mock
    private FirmaRepository firmaRepository;

    @Mock
    private UmowaRepository umowaRepository;

    private FirmaKlientService service;

    @BeforeEach
    void setUp() {
        service = new FirmaKlientService(klientRepository, firmaRepository, umowaRepository);
    }

    private static KlientRequest request(String nip) {
        return new KlientRequest("Softex", nip, ADRES, "Jan Nowak", "hr@softex.pl", "IT");
    }

    private static FirmaKlient klient(Long id) {
        FirmaKlient klient = new FirmaKlient("Softex", "1234567890", ADRES.toAdres(), "Jan Nowak", "hr@softex.pl",
                "IT");
        ReflectionTestUtils.setField(klient, "id", id);
        return klient;
    }

    @Test
    void create_wolnyNip_zapisujeIZwracaKlienta() {
        when(firmaRepository.existsByNip("1234567890")).thenReturn(false);
        when(klientRepository.save(any(FirmaKlient.class))).thenAnswer(wywolanie -> wywolanie.getArgument(0));

        KlientResponse wynik = service.create(request("1234567890"));

        assertThat(wynik.nazwa()).isEqualTo("Softex");
        assertThat(wynik.nip()).isEqualTo("1234567890");
        assertThat(wynik.adres()).isEqualTo(ADRES);
        assertThat(wynik.branza()).isEqualTo("IT");
        verify(klientRepository).save(any(FirmaKlient.class));
    }

    @Test
    void create_nipZajety_rzucaBusinessRuleException() {
        when(firmaRepository.existsByNip("1234567890")).thenReturn(true);

        assertThatThrownBy(() -> service.create(request("1234567890")))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("1234567890");
        verify(klientRepository, never()).save(any());
    }

    @Test
    void findById_nieistniejaceId_rzucaNotFoundException() {
        when(klientRepository.findById(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.findById(99L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Nie znaleziono: Klient o id 99");
    }

    @Test
    void update_poprawneDane_zmieniaPolaKlienta() {
        FirmaKlient istniejacy = klient(5L);
        when(klientRepository.findById(5L)).thenReturn(Optional.of(istniejacy));
        when(firmaRepository.existsByNipAndIdNot("1111111111", 5L)).thenReturn(false);
        KlientRequest zmiana = new KlientRequest("Softex SA", "1111111111", ADRES, "Ewa Lis", "kadry@softex.pl",
                "Finanse");

        KlientResponse wynik = service.update(5L, zmiana);

        assertThat(wynik.id()).isEqualTo(5L);
        assertThat(wynik.nazwa()).isEqualTo("Softex SA");
        assertThat(wynik.nip()).isEqualTo("1111111111");
        assertThat(wynik.przedstawiciel()).isEqualTo("Ewa Lis");
        assertThat(istniejacy.getBranza()).isEqualTo("Finanse");
    }

    @Test
    void update_nipZajetyPrzezInnaFirme_rzucaBusinessRuleException() {
        when(klientRepository.findById(5L)).thenReturn(Optional.of(klient(5L)));
        when(firmaRepository.existsByNipAndIdNot("2222222222", 5L)).thenReturn(true);

        assertThatThrownBy(() -> service.update(5L, request("2222222222")))
                .isInstanceOf(BusinessRuleException.class);
    }

    @Test
    void delete_klientZUmowami_rzucaBusinessRuleException() {
        FirmaKlient klient = klient(5L);
        when(klientRepository.findById(5L)).thenReturn(Optional.of(klient));
        when(umowaRepository.existsByKlientId(5L)).thenReturn(true);

        assertThatThrownBy(() -> service.delete(5L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("umowy");
        verify(klientRepository, never()).delete(any());
    }

    @Test
    void delete_klientBezUmow_usuwaKlienta() {
        FirmaKlient klient = klient(5L);
        when(klientRepository.findById(5L)).thenReturn(Optional.of(klient));
        when(umowaRepository.existsByKlientId(5L)).thenReturn(false);

        service.delete(5L);

        verify(klientRepository).delete(klient);
    }
}
