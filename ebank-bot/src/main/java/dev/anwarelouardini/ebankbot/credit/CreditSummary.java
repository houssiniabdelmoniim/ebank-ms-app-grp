package dev.anwarelouardini.ebankbot.credit;

import java.math.BigDecimal;

// Ce que credit-service renvoie sur une demande. status : PENDING, ACCEPTED ou REFUSED
public record CreditSummary(String reference, BigDecimal amount, Integer durationMonths, String status, String reason) {
}
