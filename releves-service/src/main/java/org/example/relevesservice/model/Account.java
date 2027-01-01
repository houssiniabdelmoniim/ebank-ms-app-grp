package org.example.relevesservice.model;

import java.math.BigDecimal;
import java.time.Instant;

/** Un compte lu dans ebank-service. balance est le solde actuel. */
public record Account(String id, Instant createdAt, BigDecimal balance, String type, Long customerId) {
}
