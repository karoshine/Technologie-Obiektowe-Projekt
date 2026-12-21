package pl.agh.edu.targi.auth;

import java.util.Objects;
import org.springframework.stereotype.Component;

@Component
public class AktualnyUzytkownik {

    private final ThreadLocal<KontekstUzytkownika> kontekst = new ThreadLocal<>();

    public KontekstUzytkownika pobierz() {
        KontekstUzytkownika aktualny = kontekst.get();
        return aktualny != null ? aktualny : KontekstUzytkownika.domyslny();
    }

    public void ustaw(KontekstUzytkownika nowyKontekst) {
        kontekst.set(Objects.requireNonNull(nowyKontekst, "Kontekst użytkownika nie może być null"));
    }

    public void wyczysc() {
        kontekst.remove();
    }
}
