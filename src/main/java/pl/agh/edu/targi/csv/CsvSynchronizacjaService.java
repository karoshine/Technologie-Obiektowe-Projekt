package pl.agh.edu.targi.csv;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.agh.edu.targi.common.NotFoundException;

@Service
public class CsvSynchronizacjaService {

    private final CsvService csvService;
    private final List<CsvZbior<?>> uporzadkowaneZbiory;
    private final Map<String, CsvZbior<?>> zbioryWgNazwy;

    public CsvSynchronizacjaService(CsvService csvService, List<CsvZbior<?>> zbiory) {
        this.csvService = csvService;
        this.uporzadkowaneZbiory = zbiory.stream()
                .sorted(Comparator.comparingInt(CsvZbior::kolejnoscImportu))
                .toList();
        Map<String, CsvZbior<?>> mapa = new LinkedHashMap<>();
        for (CsvZbior<?> zbior : this.uporzadkowaneZbiory) {
            mapa.put(zbior.nazwaZbioru(), zbior);
        }
        this.zbioryWgNazwy = Map.copyOf(mapa);
    }

    public List<String> dostepneZbiory() {
        return List.copyOf(zbioryWgNazwy.keySet());
    }

    @Transactional(readOnly = true)
    public byte[] eksportujZbior(String nazwaZbioru) {
        return eksportujDoBajtow(pobierzZbior(nazwaZbioru));
    }

    @Transactional
    public CsvImportWynik importujZbior(String nazwaZbioru, InputStream wejscie, String nazwaPliku) {
        CsvZbior<?> zbior = pobierzZbior(nazwaZbioru);
        String plik = (nazwaPliku == null || nazwaPliku.isBlank()) ? nazwaZbioru + ".csv" : nazwaPliku;
        return wykonajImportZbioru(zbior, wejscie, plik);
    }

    @Transactional(readOnly = true)
    public List<String> eksportujWszystko(Path katalog) {
        List<String> zapisanePliki = new ArrayList<>();
        for (CsvZbior<?> zbior : uporzadkowaneZbiory) {
            String nazwaPliku = zbior.nazwaZbioru() + ".csv";
            eksportujZbiorDoPliku(zbior, katalog.resolve(nazwaPliku));
            zapisanePliki.add(nazwaPliku);
        }
        return zapisanePliki;
    }

    @Transactional
    public List<CsvImportWynik> importujWszystko(Path katalog) {
        return importujWszystkoZeZrodla(nazwaPliku -> {
            Path plik = katalog.resolve(nazwaPliku);
            if (!Files.exists(plik)) {
                throw new CsvImportException(nazwaPliku, 1, "brak pliku w katalogu " + katalog);
            }
            try {
                return Files.newInputStream(plik);
            } catch (IOException ex) {
                throw new CsvImportException(nazwaPliku, 1, "nie udało się otworzyć pliku: " + ex.getMessage(), ex);
            }
        });
    }

    @Transactional
    public List<CsvImportWynik> importujWszystkoZeZrodla(Function<String, InputStream> dostawcaStrumienia) {
        List<CsvImportWynik> wyniki = new ArrayList<>();
        for (CsvZbior<?> zbior : uporzadkowaneZbiory) {
            String nazwaPliku = zbior.nazwaZbioru() + ".csv";
            try (InputStream wejscie = dostawcaStrumienia.apply(nazwaPliku)) {
                wyniki.add(wykonajImportZbioru(zbior, wejscie, nazwaPliku));
            } catch (IOException ex) {
                throw new CsvImportException(nazwaPliku, 1, "błąd zamknięcia strumienia pliku", ex);
            }
        }
        return wyniki;
    }

    private CsvZbior<?> pobierzZbior(String nazwaZbioru) {
        CsvZbior<?> zbior = zbioryWgNazwy.get(nazwaZbioru);
        if (zbior == null) {
            throw new NotFoundException("Nieznany zbiór CSV: " + nazwaZbioru);
        }
        return zbior;
    }

    private <T> byte[] eksportujDoBajtow(CsvZbior<T> zbior) {
        return csvService.eksportujDoBajtow(zbior, zbior.pobierzDoEksportu());
    }

    private <T> void eksportujZbiorDoPliku(CsvZbior<T> zbior, Path plik) {
        csvService.eksportujDoPliku(zbior, zbior.pobierzDoEksportu(), plik);
    }

    private <T> CsvImportWynik wykonajImportZbioru(CsvZbior<T> zbior, InputStream wejscie, String nazwaPliku) {
        List<CsvWiersz<T>> wiersze = csvService.importujWiersze(zbior, wejscie, nazwaPliku);
        int dodane = 0;
        int zaktualizowane = 0;
        for (CsvWiersz<T> wiersz : wiersze) {
            try {
                boolean nowy = zbior.zapiszLubAktualizuj(wiersz.obiekt());
                if (nowy) {
                    dodane++;
                } else {
                    zaktualizowane++;
                }
            } catch (CsvImportException ex) {
                throw ex;
            } catch (RuntimeException ex) {
                throw new CsvImportException(nazwaPliku, wiersz.numerWiersza(), ex.getMessage(), ex);
            }
        }
        return new CsvImportWynik(zbior.nazwaZbioru(), dodane, zaktualizowane);
    }
}
