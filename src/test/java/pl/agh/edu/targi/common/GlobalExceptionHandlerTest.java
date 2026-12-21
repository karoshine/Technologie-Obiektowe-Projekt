package pl.agh.edu.targi.common;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.startsWith;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@WebMvcTest(controllers = GlobalExceptionHandlerTest.TestController.class)
@Import(GlobalExceptionHandlerTest.TestController.class)
class GlobalExceptionHandlerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void notFoundException_zwraca404ZKomunikatem() throws Exception {
        mockMvc.perform(get("/test/not-found"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.komunikat").value("Nie znaleziono: Umowa o id 5"))
                .andExpect(jsonPath("$.szczegoly").isEmpty());
    }

    @Test
    void businessRuleException_zwraca409ZKomunikatem() throws Exception {
        mockMvc.perform(get("/test/business-rule"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.status").value(409))
                .andExpect(jsonPath("$.komunikat").value("NIP jest już zajęty"));
    }

    @Test
    void forbiddenException_zwraca403ZKomunikatem() throws Exception {
        mockMvc.perform(get("/test/forbidden"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.status").value(403))
                .andExpect(jsonPath("$.komunikat").value("Brak uprawnień do wykonania tej operacji"))
                .andExpect(jsonPath("$.szczegoly").isEmpty());
    }

    @Test
    void niepoprawneDane_zwraca400ZListaBledowPol() throws Exception {
        mockMvc.perform(post("/test/walidacja")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nazwa\": \"\", \"email\": \"zly-email\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.szczegoly").value(contains(
                        startsWith("email: "),
                        startsWith("nazwa: "))));
    }

    @Test
    void blednyJson_zwraca400() throws Exception {
        mockMvc.perform(post("/test/walidacja")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{to nie jest json"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400));
    }

    record TestRequest(@NotBlank String nazwa, @Email String email) {
    }

    @RestController
    static class TestController {

        @GetMapping("/test/not-found")
        void notFound() {
            throw new NotFoundException("Umowa", 5L);
        }

        @GetMapping("/test/business-rule")
        void businessRule() {
            throw new BusinessRuleException("NIP jest już zajęty");
        }

        @GetMapping("/test/forbidden")
        void forbidden() {
            throw new ForbiddenException("Brak uprawnień do wykonania tej operacji");
        }

        @PostMapping("/test/walidacja")
        void walidacja(@Valid @RequestBody TestRequest request) {
        }
    }
}
