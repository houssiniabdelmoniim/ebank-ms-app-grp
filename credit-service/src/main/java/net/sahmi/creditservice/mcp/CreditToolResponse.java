package net.sahmi.creditservice.mcp;

import net.sahmi.creditservice.entities.CreditRequest;
import net.sahmi.creditservice.entities.CreditStatus;

import java.math.BigDecimal;
import java.time.Instant;

// Sans l'identifiant Keycloak du client : le modèle d'IA n'en a pas besoin
public record CreditToolResponse(String reference, BigDecimal amount, Integer durationMonths, CreditStatus status,
                                 String reason, Instant requestedAt, Instant decidedAt) {
    static CreditToolResponse from(CreditRequest creditRequest) {
        return new CreditToolResponse(
                creditRequest.getReference(),
                creditRequest.getAmount(),
                creditRequest.getDurationMonths(),
                creditRequest.getStatus(),
                creditRequest.getReason(),
                creditRequest.getRequestedAt(),
                creditRequest.getDecidedAt());
    }
}
