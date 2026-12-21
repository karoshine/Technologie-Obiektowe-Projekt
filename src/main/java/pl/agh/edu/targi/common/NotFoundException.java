package pl.agh.edu.targi.common;

public class NotFoundException extends RuntimeException {

    public NotFoundException(String komunikat) {
        super(komunikat);
    }

    public NotFoundException(String encja, Long id) {
        this("Nie znaleziono: " + encja + " o id " + id);
    }
}
