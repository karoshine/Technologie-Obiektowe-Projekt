package pl.agh.edu.targi.csv;

import java.util.List;

public record CsvEksportWszystkoResponse(
        String katalog,
        List<String> pliki) {
}
