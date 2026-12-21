package pl.agh.edu.targi.auth;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.Operation;
import io.swagger.v3.oas.models.info.Info;
import io.swagger.v3.oas.models.media.Schema;
import io.swagger.v3.oas.models.media.StringSchema;
import io.swagger.v3.oas.models.parameters.Parameter;
import java.util.List;
import org.springdoc.core.customizers.OperationCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI targiOpenApi() {
        return new OpenAPI().info(new Info()
                .title("Targi pracy — API")
                .version("2.0")
                .description("REST API systemu obsługi targów pracy. Wybór aktywnej roli realizowany jest "
                        + "przez opcjonalne nagłówki X-Rola (BIURO, KSIEGOWOSC, DOSTAWCA) oraz X-Dostawca-Id "
                        + "(wymagany dla roli DOSTAWCA). Brak nagłówka X-Rola oznacza rolę domyślną BIURO."));
    }

    @Bean
    public OperationCustomizer naglowkiAutoryzacjiCustomizer() {
        return (operation, handlerMethod) -> {
            if ("uzytkownicy".equals(handlerMethod.getMethod().getName())
                    && handlerMethod.getBeanType().equals(AuthController.class)) {
                return operation;
            }
            dodajNaglowekJesliBrak(operation, new Parameter()
                    .in("header")
                    .name(AutoryzacjaInterceptor.NAGLOWEK_ROLA)
                    .required(false)
                    .description("Rola użytkownika: BIURO (domyślna), KSIEGOWOSC lub DOSTAWCA")
                    .schema(new StringSchema()._enum(List.of("BIURO", "KSIEGOWOSC", "DOSTAWCA"))));
            dodajNaglowekJesliBrak(operation, new Parameter()
                    .in("header")
                    .name(AutoryzacjaInterceptor.NAGLOWEK_DOSTAWCA_ID)
                    .required(false)
                    .description("Identyfikator dostawcy usług (wymagany dla roli DOSTAWCA)")
                    .schema(new Schema<Long>().type("integer").format("int64")));
            return operation;
        };
    }

    private void dodajNaglowekJesliBrak(Operation operation, Parameter parametr) {
        List<Parameter> parametry = operation.getParameters();
        boolean istnieje = parametry != null && parametry.stream()
                .anyMatch(p -> parametr.getName().equalsIgnoreCase(p.getName())
                        && "header".equalsIgnoreCase(p.getIn()));
        if (!istnieje) {
            operation.addParametersItem(parametr);
        }
    }
}
