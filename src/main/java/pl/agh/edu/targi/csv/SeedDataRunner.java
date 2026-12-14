package pl.agh.edu.targi.csv;

import java.io.IOException;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;
import pl.agh.edu.targi.firma.FirmaRepository;

@Component
@ConditionalOnProperty(name = "targi.seed.enabled", havingValue = "true", matchIfMissing = true)
public class SeedDataRunner implements ApplicationRunner {

    private final FirmaRepository firmaRepository;
    private final CsvSynchronizacjaService synchronizacjaService;

    public SeedDataRunner(FirmaRepository firmaRepository, CsvSynchronizacjaService synchronizacjaService) {
        this.firmaRepository = firmaRepository;
        this.synchronizacjaService = synchronizacjaService;
    }

    @Override
    public void run(ApplicationArguments args) {
        zaladujJesliPustaBaza();
    }

    public boolean zaladujJesliPustaBaza() {
        if (firmaRepository.count() > 0) {
            return false;
        }
        synchronizacjaService.importujWszystkoZeZrodla(nazwaPliku -> {
            ClassPathResource zasob = new ClassPathResource("seed/" + nazwaPliku);
            try {
                return zasob.getInputStream();
            } catch (IOException ex) {
                throw new CsvImportException(nazwaPliku, 1, "brak pliku danych przykładowych seed/" + nazwaPliku, ex);
            }
        });
        return true;
    }
}
