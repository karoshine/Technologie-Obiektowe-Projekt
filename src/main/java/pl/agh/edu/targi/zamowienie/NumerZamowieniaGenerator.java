package pl.agh.edu.targi.zamowienie;

import java.time.LocalDate;
import org.springframework.stereotype.Component;

@Component
public class NumerZamowieniaGenerator {

    private final ZamowienieRepository zamowienieRepository;

    public NumerZamowieniaGenerator(ZamowienieRepository zamowienieRepository) {
        this.zamowienieRepository = zamowienieRepository;
    }

    public String nastepnyNumer(LocalDate dataZlozenia) {
        int rok = dataZlozenia.getYear();
        String prefiks = "ZAM/" + rok + "/";
        int maksymalnyNumer = zamowienieRepository.findByNumerStartingWith(prefiks).stream()
                .map(Zamowienie::getNumer)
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
