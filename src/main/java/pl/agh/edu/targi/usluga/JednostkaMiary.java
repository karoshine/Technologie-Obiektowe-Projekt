package pl.agh.edu.targi.usluga;

public enum JednostkaMiary {
    SZT,
    STRONA,
    OSOBA,
    NOCLEG,
    PRODUKT,
    M,
    M2;

    public boolean czyWymagaCalkowitej() {
        return this != M && this != M2;
    }
}
