package net.sahmi.creditservice.dtos;

import net.sahmi.creditservice.entities.Channel;
import net.sahmi.creditservice.entities.CreditRequest;
import net.sahmi.creditservice.entities.CreditStatus;

import java.math.BigDecimal;
import java.time.Instant;

public record CreditResponse(String reference, String customerId, BigDecimal amount, Integer durationMonths,
                             Channel channel, CreditStatus status, String reason,
                             Instant requestedAt, Instant decidedAt) {
    public static CreditResponse from(CreditRequest creditRequest) {
        return new CreditResponse(
                creditRequest.getReference(),
                creditRequest.getCustomerId(),
                creditRequest.getAmount(),
                creditRequest.getDurationMonths(),
                creditRequest.getChannel(),
                creditRequest.getStatus(),
                creditRequest.getReason(),
                creditRequest.getRequestedAt(),
                creditRequest.getDecidedAt());
    }
}
