package org.example.dataanalyticsservice.model;

import java.time.Instant;

public record CreditEvent(String eventId, String reference, String customerId,
                          String channel, String status, String reason,
                          Instant requestedAt, Instant occurredAt) {
}