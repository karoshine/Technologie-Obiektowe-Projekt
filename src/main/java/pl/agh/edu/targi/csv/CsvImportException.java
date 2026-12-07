package pl.agh.edu.targi.csv;

public class CsvImportException extends RuntimeException {

    private final String nazwaPliku;
    private final long numerWiersza;

    public CsvImportException(String nazwaPliku, long numerWiersza, String przyczyna) {
        super("plik " + nazwaPliku + ", wiersz " + numerWiersza + ": " + przyczyna);
        this.nazwaPliku = nazwaPliku;
        this.numerWiersza = numerWiersza;
    }

    public CsvImportException(String nazwaPliku, long numerWiersza, String przyczyna, Throwable cause) {
        super("plik " + nazwaPliku + ", wiersz " + numerWiersza + ": " + przyczyna, cause);
        this.nazwaPliku = nazwaPliku;
        this.numerWiersza = numerWiersza;
    }

    public String getNazwaPliku() {
        return nazwaPliku;
    }

    public long getNumerWiersza() {
        return numerWiersza;
    }
}
