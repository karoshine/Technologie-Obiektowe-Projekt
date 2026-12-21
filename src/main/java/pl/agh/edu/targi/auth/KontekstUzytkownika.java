package pl.agh.edu.targi.auth;

import java.util.Objects;

public record KontekstUzytkownika(RolaUzytkownika rola, Long dostawcaId) {

    public KontekstUzytkownika {
        Objects.requireNonNull(rola, "Rola użytkownika jest wymagana");
    }

    public static KontekstUzytkownika domyslny() {
        return new KontekstUzytkownika(RolaUzytkownika.BIURO, null);
    }
}
