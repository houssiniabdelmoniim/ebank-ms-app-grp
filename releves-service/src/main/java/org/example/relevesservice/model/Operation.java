package org.example.relevesservice.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Une opération lue dans ebank-service. Le montant est toujours positif. */
public record Operation(LocalDateTime operationDate, OperationType type, BigDecimal amount, String label) {

    public BigDecimal signedAmount() {
        return type == OperationType.CREDIT ? amount : amount.negate();
    }
}
