package org.example.dataanalyticsservice.model;

import java.time.Instant;

public record CreditState(String reference, String status,
                          Instant requestedAt, Instant decidedAt) {

    public static CreditState empty() {
        return new CreditState(null, null, null, null);
    }

    public CreditState apply(CreditEvent event) {
        if (isDecision(event.status())) {
            if (decided()) return this;
            return new CreditState(event.reference(), event.status(),
                    event.requestedAt(), event.occurredAt());
        }
        if (status != null) return this;
        return new CreditState(event.reference(), event.status(), event.requestedAt(), null);
    }

    public boolean decided() {
        return isDecision(status);
    }
    private static boolean isDecision(String value) {
        return "ACCEPTED".equals(value) || "REFUSED".equals(value);
    }
}