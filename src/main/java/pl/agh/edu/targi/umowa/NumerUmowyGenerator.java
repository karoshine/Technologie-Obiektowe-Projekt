package pl.agh.edu.targi.umowa;

import java.time.LocalDate;
import org.springframework.stereotype.Component;

@Component
public class NumerUmowyGenerator {

    private final UmowaRepository umowaRepository;

    public NumerUmowyGenerator(UmowaRepository umowaRepository) {
        this.umowaRepository = umowaRepository;
    }

    public String nastepnyNumer(LocalDate dataZawarcia) {
        int rok = dataZawarcia.getYear();
        String prefiks = "UM/" + rok + "/";
        int maksymalnyNumer = umowaRepository.findByNumerStartingWith(prefiks).stream()
                .map(Umowa::getNumer)
                .map(numer -> numer.substring(prefiks.length()))
                .mapToInt(this::parsujNumer)
                .max()
                .orElse(0);
        return prefiks + String.format("%04d", maksymalnyNumer + 1);
    }

    private int parsujNumer(String czescNumeryczna) {
        try {
            return Integer.parseInt(czescNumeryczna);
        } catch (NumberFormatException ex) {
            return 0;
        }
    }
}
