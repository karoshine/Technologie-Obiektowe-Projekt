package pl.agh.edu.targi.firma;

public interface FirmaRequest {

    String nazwa();

    String nip();

    AdresDto adres();

    String przedstawiciel();

    String email();
}
