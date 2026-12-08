package pl.agh.edu.targi.firma;

public record KlientResponse(
        Long id,
        String nazwa,
        String nip,
        AdresDto adres,
        String przedstawiciel,
        String email,
        String branza) {

    public static KlientResponse from(FirmaKlient klient) {
        return new KlientResponse(klient.getId(), klient.getNazwa(), klient.getNip(),
                AdresDto.from(klient.getAdres()), klient.getPrzedstawiciel(), klient.getEmail(), klient.getBranza());
    }
}
