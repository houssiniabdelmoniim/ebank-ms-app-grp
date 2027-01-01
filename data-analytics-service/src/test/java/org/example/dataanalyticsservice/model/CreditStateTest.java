package org.example.dataanalyticsservice.model;

import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class CreditStateTest {

    private static final Instant ASKED = Instant.parse("2026-12-31T10:00:00Z");
    private static final Instant ANSWERED = Instant.parse("2026-12-31T12:00:00Z");

    private CreditEvent event(String status, Instant occurredAt) {
        return new CreditEvent("e1", "CR-1", "c1", "ANGULAR", status, null, ASKED, occurredAt);
    }

    @Test
    void replayedDecisionChangesNothing() {
        CreditState once = CreditState.empty().apply(event("ACCEPTEE", ANSWERED));
        CreditState twice = once.apply(event("ACCEPTEE", ANSWERED));

        assertThat(twice).isEqualTo(once);
    }

    @Test
    void lateRequestDoesNotUndoDecision() {
        CreditState state = CreditState.empty()
                .apply(event("ACCEPTEE", ANSWERED))
                .apply(event("EN_ATTENTE", ASKED));

        assertThat(state.status()).isEqualTo("ACCEPTEE");
        assertThat(state.decidedAt()).isEqualTo(ANSWERED);
    }

    @Test
    void requestAloneIsPending() {
        CreditState state = CreditState.empty().apply(event("EN_ATTENTE", ASKED));

        assertThat(state.decided()).isFalse();
    }
}