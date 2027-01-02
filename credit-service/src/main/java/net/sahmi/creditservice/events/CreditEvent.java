package net.sahmi.creditservice.events;

import net.sahmi.creditservice.entities.Channel;
import net.sahmi.creditservice.entities.CreditRequest;
import net.sahmi.creditservice.entities.CreditStatus;

import java.time.Instant;
import java.util.UUID;

// occurredAt : date du dépôt pour credit-requested, date de la décision pour credit-decided
public record CreditEvent(String eventId, String reference, String customerId, Channel channel, CreditStatus status,
                          String reason, Instant requestedAt, Instant occurredAt) {
    public static CreditEvent from(CreditRequest creditRequest) {
        boolean pending = creditRequest.getStatus() == CreditStatus.PENDING;
        return new CreditEvent(
                UUID.randomUUID().toString(),
                creditRequest.getReference(),
                creditRequest.getCustomerId(),
                creditRequest.getChannel(),
                creditRequest.getStatus(),
                creditRequest.getReason(),
                creditRequest.getRequestedAt(),
                pending ? creditRequest.getRequestedAt() : creditRequest.getDecidedAt());
    }
}
