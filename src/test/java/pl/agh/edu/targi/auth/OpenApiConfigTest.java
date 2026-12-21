package pl.agh.edu.targi.auth;

import static org.assertj.core.api.Assertions.assertThat;

import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.parameters.Parameter;
import java.lang.reflect.Method;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.web.method.HandlerMethod;

class OpenApiConfigTest {

    private final OpenApiConfig config = new OpenApiConfig();

    @Test
    void naglowkiAutoryzacjiCustomizer_dodajeOpcjonalneNaglowkiBezDuplikatow() throws Exception {
        OperationCustomizer customizer = config.naglowkiAutoryzacjiCustomizer();
        Method metodaJa = AuthController.class.getMethod("ja");
        HandlerMethod handlerMethod = new HandlerMethod(new AuthController(null), metodaJa);
        Operation operation = new Operation();

        customizer.customize(operation, handlerMethod);
        customizer.customize(operation, handlerMethod);

        List<Parameter> parametry = operation.getParameters();
        assertThat(parametry).hasSize(2);
        assertThat(parametry)
                .extracting(Parameter::getName, Parameter::getIn, Parameter::getRequired)
                .containsExactlyInAnyOrder(
                        org.assertj.core.groups.Tuple.tuple("X-Rola", "header", false),
                        org.assertj.core.groups.Tuple.tuple("X-Dostawca-Id", "header", false));

        Parameter naglowekRola = parametry.stream()
                .filter(p -> "X-Rola".equals(p.getName()))
                .findFirst()
                .orElseThrow();
        assertThat(naglowekRola.getSchema().getEnum())
                .containsExactly("BIURO", "KSIEGOWOSC", "DOSTAWCA");
    }

    @Test
    void naglowkiAutoryzacjiCustomizer_pomijaListeUzytkownikow() throws Exception {
        OperationCustomizer customizer = config.naglowkiAutoryzacjiCustomizer();
        Method metodaUzytkownicy = AuthController.class.getMethod("uzytkownicy");
        HandlerMethod handlerMethod = new HandlerMethod(new AuthController(null), metodaUzytkownicy);
        Operation operation = new Operation();

        customizer.customize(operation, handlerMethod);

        assertThat(operation.getParameters()).isNull();
    }
}
