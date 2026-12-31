package org.example.dataanalyticsservice.model;

import java.time.Instant;

public record CreditState(String reference, String status,
                          Instant requestedAt, Instant decidedAt) {

    public static CreditState empty() {
        return new CreditState(null, null, null, null);
    }

    public CreditState apply(CreditEvent event) {
        if (!"EN_ATTENTE".equals(event.status())) {          // a decision
            if (decided()) return this;                      // already decided: ignore
            return new CreditState(event.reference(), event.status(),
                    event.requestedAt(), event.occurredAt());
        }
        if (status != null) return this;                     // never go back to pending
        return new CreditState(event.reference(), event.status(), event.requestedAt(), null);
    }

    public boolean decided() {
        return status != null && !"EN_ATTENTE".equals(status);
    }
}