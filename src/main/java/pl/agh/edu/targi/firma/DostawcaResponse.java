package pl.agh.edu.targi.firma;

public record DostawcaResponse(
        Long id,
        String nazwa,
        String nip,
        AdresDto adres,
        String przedstawiciel,
        String email,
        RodzajUslugi rodzajUslugi) {

    public static DostawcaResponse from(DostawcaUslug dostawca) {
        return new DostawcaResponse(dostawca.getId(), dostawca.getNazwa(), dostawca.getNip(),
                AdresDto.from(dostawca.getAdres()), dostawca.getPrzedstawiciel(), dostawca.getEmail(),
                dostawca.getRodzajUslugi());
    }
}
