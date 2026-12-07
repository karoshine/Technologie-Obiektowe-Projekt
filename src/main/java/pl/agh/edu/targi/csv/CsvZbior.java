package pl.agh.edu.targi.csv;

import java.util.List;

public interface CsvZbior<T> extends CsvMapper<T> {

    int kolejnoscImportu();

    List<T> pobierzDoEksportu();

    boolean zapiszLubAktualizuj(T rekord);
}
