package pl.agh.edu.targi.common;

public class BusinessRuleException extends RuntimeException {

    public BusinessRuleException(String komunikat) {
        super(komunikat);
    }
}
