package pl.agh.edu.targi.common;

import java.util.List;

public record ErrorResponse(int status, String komunikat, List<String> szczegoly) {

    public static ErrorResponse of(int status, String komunikat) {
        return new ErrorResponse(status, komunikat, List.of());
    }
}
