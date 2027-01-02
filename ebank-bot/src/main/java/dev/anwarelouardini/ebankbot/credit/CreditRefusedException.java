package dev.anwarelouardini.ebankbot.credit;

// Refus expliqué par credit-service : le message peut être montré au client
public class CreditRefusedException extends RuntimeException {
    public CreditRefusedException(String message) {
        super(message);
    }
}
