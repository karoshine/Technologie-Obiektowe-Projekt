package pl.agh.edu.targi.common;

public class ForbiddenException extends RuntimeException {

    public ForbiddenException(String komunikat) {
        super(komunikat);
    }
}
