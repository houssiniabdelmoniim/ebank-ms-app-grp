package dev.anwarelouardini.ebankbot.agents;

public record BankUser(String conversationId, boolean advisor, Long customerId) {

    public static BankUser advisor(String conversationId) {
        return new BankUser(conversationId, true, null);
    }

    public static BankUser customer(String conversationId, Long customerId) {
        return new BankUser(conversationId, false, customerId);
    }

    // Personne n'a prouvé son identité : aucun accès aux données de la banque
    public static BankUser unknown(String conversationId) {
        return new BankUser(conversationId, false, null);
    }

}
