package pl.agh.edu.targi.csv;

public record CsvWiersz<T>(
        long numerWiersza,
        T obiekt) {
}
