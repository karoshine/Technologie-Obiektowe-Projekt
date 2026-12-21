package pl.agh.edu.targi.auth;

import pl.agh.edu.targi.firma.DostawcaUslug;
import pl.agh.edu.targi.firma.RodzajUslugi;

public record ProfilUzytkownikaDto(
        RolaUzytkownika rola,
        Long dostawcaId,
        String etykieta,
        RodzajUslugi rodzajUslugi) {

    public static ProfilUzytkownikaDto biuro() {
        return new ProfilUzytkownikaDto(RolaUzytkownika.BIURO, null, "Biuro targów", null);
    }

    public static ProfilUzytkownikaDto ksiegowosc() {
        return new ProfilUzytkownikaDto(RolaUzytkownika.KSIEGOWOSC, null, "Księgowość", null);
    }

    public static ProfilUzytkownikaDto dostawca(DostawcaUslug dostawca) {
        String etykieta = dostawca.getNazwa() + " (" + dostawca.getRodzajUslugi().name() + ")";
        return new ProfilUzytkownikaDto(RolaUzytkownika.DOSTAWCA, dostawca.getId(), etykieta,
                dostawca.getRodzajUslugi());
    }
}
