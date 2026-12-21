package pl.agh.edu.targi.auth;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.util.Locale;
import org.springframework.web.servlet.HandlerInterceptor;
import pl.agh.edu.targi.common.NotFoundException;
import pl.agh.edu.targi.firma.DostawcaUslugRepository;

public class AutoryzacjaInterceptor implements HandlerInterceptor {

    public static final String NAGLOWEK_ROLA = "X-Rola";
    public static final String NAGLOWEK_DOSTAWCA_ID = "X-Dostawca-Id";

    private final AktualnyUzytkownik aktualnyUzytkownik;
    private final DostawcaUslugRepository dostawcaUslugRepository;

    public AutoryzacjaInterceptor(AktualnyUzytkownik aktualnyUzytkownik,
            DostawcaUslugRepository dostawcaUslugRepository) {
        this.aktualnyUzytkownik = aktualnyUzytkownik;
        this.dostawcaUslugRepository = dostawcaUslugRepository;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        aktualnyUzytkownik.wyczysc();
        String wartoscRoli = request.getHeader(NAGLOWEK_ROLA);
        if (wartoscRoli == null || wartoscRoli.isBlank()) {
            aktualnyUzytkownik.ustaw(KontekstUzytkownika.domyslny());
            return true;
        }

        RolaUzytkownika rola = parsujRole(wartoscRoli);
        if (rola == RolaUzytkownika.DOSTAWCA) {
            Long dostawcaId = parsujDostawcaId(request.getHeader(NAGLOWEK_DOSTAWCA_ID));
            if (!dostawcaUslugRepository.existsById(dostawcaId)) {
                throw new NotFoundException("Dostawca usług", dostawcaId);
            }
            aktualnyUzytkownik.ustaw(new KontekstUzytkownika(rola, dostawcaId));
        } else {
            aktualnyUzytkownik.ustaw(new KontekstUzytkownika(rola, null));
        }
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler,
            Exception ex) {
        aktualnyUzytkownik.wyczysc();
    }

    private RolaUzytkownika parsujRole(String wartoscRoli) {
        String znormalizowana = wartoscRoli.trim();
        try {
            return RolaUzytkownika.valueOf(znormalizowana.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException ex) {
            throw new IllegalArgumentException("Nieznana rola użytkownika w nagłówku X-Rola: " + znormalizowana);
        }
    }

    private Long parsujDostawcaId(String wartoscDostawcy) {
        if (wartoscDostawcy == null || wartoscDostawcy.isBlank()) {
            throw new IllegalArgumentException("Dla roli DOSTAWCA wymagany jest nagłówek X-Dostawca-Id");
        }
        String znormalizowana = wartoscDostawcy.trim();
        try {
            long dostawcaId = Long.parseLong(znormalizowana);
            if (dostawcaId <= 0) {
                throw new IllegalArgumentException(
                        "Niepoprawny identyfikator dostawcy w nagłówku X-Dostawca-Id: " + znormalizowana);
            }
            return dostawcaId;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(
                    "Niepoprawny identyfikator dostawcy w nagłówku X-Dostawca-Id: " + znormalizowana);
        }
    }
}
