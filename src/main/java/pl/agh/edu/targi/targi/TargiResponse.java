package pl.agh.edu.targi.targi;

import java.time.LocalDate;

public record TargiResponse(
        Long id,
        String nazwa,
        LocalDate dataOd,
        LocalDate dataDo,
        Long biuroId,
        String nazwaBiura) {

    public static TargiResponse from(Targi targi) {
        return new TargiResponse(
                targi.getId(),
                targi.getNazwa(),
                targi.getDataOd(),
                targi.getDataDo(),
                targi.getBiuro().getId(),
                targi.getBiuro().getNazwa());
    }
}
