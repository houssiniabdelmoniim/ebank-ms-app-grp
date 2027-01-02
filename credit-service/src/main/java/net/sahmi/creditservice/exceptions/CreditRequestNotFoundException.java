package net.sahmi.creditservice.exceptions;

public class CreditRequestNotFoundException extends RuntimeException {
    public CreditRequestNotFoundException(String reference) {
        super("Demande de crédit " + reference + " introuvable");
    }
}
