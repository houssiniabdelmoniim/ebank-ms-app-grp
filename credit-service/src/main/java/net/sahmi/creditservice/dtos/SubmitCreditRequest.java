package net.sahmi.creditservice.dtos;

import java.math.BigDecimal;

public record SubmitCreditRequest(BigDecimal amount, Integer durationMonths) {
}
