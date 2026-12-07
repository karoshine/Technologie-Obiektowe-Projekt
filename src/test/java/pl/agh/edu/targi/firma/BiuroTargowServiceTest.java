package pl.agh.edu.targi.firma;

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
import pl.agh.edu.targi.targi.TargiRepository;
import pl.agh.edu.targi.umowa.UmowaRepository;

@ExtendWith(MockitoExtension.class)
class BiuroTargowServiceTest {

    @Mock
    private BiuroTargowRepository biuroRepository;

    @Mock
    private FirmaRepository firmaRepository;

    @Mock
    private TargiRepository targiRepository;

    @Mock
    private UmowaRepository umowaRepository;

    private BiuroTargowService service;
    private BiuroTargow biuro;

    @BeforeEach
    void setUp() {
        service = new BiuroTargowService(biuroRepository, firmaRepository, targiRepository, umowaRepository);
        biuro = new BiuroTargow("Biuro Targów Kraków", "1111111111", new Adres("ul. Targowa 5", "31-100", "Kraków"),
                "Ewa Lis", "biuro@targi.pl");
        ReflectionTestUtils.setField(biuro, "id", 3L);
        when(biuroRepository.findById(3L)).thenReturn(Optional.of(biuro));
    }

    @Test
    void delete_biuroOrganizujaceTargi_rzucaBusinessRuleException() {
        when(targiRepository.existsByBiuroId(3L)).thenReturn(true);

        assertThatThrownBy(() -> service.delete(3L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("targi");
        verify(biuroRepository, never()).delete(any());
    }

    @Test
    void delete_biuroZUmowami_rzucaBusinessRuleException() {
        when(targiRepository.existsByBiuroId(3L)).thenReturn(false);
        when(umowaRepository.existsByBiuroId(3L)).thenReturn(true);

        assertThatThrownBy(() -> service.delete(3L))
                .isInstanceOf(BusinessRuleException.class)
                .hasMessageContaining("umowy");
        verify(biuroRepository, never()).delete(any());
    }

    @Test
    void delete_biuroBezPowiazan_usuwaBiuro() {
        when(targiRepository.existsByBiuroId(3L)).thenReturn(false);
        when(umowaRepository.existsByBiuroId(3L)).thenReturn(false);

        service.delete(3L);

        verify(biuroRepository).delete(biuro);
    }
}
