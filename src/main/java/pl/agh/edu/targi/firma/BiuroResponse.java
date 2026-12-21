package pl.agh.edu.targi.firma;

public record BiuroResponse(
        Long id,
        String nazwa,
        String nip,
        AdresDto adres,
        String przedstawiciel,
        String email) {

    public static BiuroResponse from(BiuroTargow biuro) {
        return new BiuroResponse(biuro.getId(), biuro.getNazwa(), biuro.getNip(),
                AdresDto.from(biuro.getAdres()), biuro.getPrzedstawiciel(), biuro.getEmail());
    }
}
