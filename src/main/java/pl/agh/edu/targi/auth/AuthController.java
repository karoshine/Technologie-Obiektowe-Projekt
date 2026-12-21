package pl.agh.edu.targi.auth;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @GetMapping("/uzytkownicy")
    public List<ProfilUzytkownikaDto> uzytkownicy() {
        return authService.dostepneProfile();
    }

    @GetMapping("/ja")
    public ProfilUzytkownikaDto ja() {
        return authService.aktualnyProfil();
    }
}
