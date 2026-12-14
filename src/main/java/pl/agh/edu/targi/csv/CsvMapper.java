package pl.agh.edu.targi.csv;

import org.apache.commons.csv.CSVRecord;

public interface CsvMapper<T> {

    String nazwaZbioru();

    String[] naglowki();

    String[] doWiersza(T obiekt);

    T zWiersza(CSVRecord wiersz);
}
