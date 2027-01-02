package net.sahmi.creditservice.exceptions;

public class CreditAlreadyDecidedException extends RuntimeException {
    public CreditAlreadyDecidedException(String reference) {
        super("La demande " + reference + " est déjà traitée");
    }
}
