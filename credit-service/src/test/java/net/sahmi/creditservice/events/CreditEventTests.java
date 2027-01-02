package net.sahmi.creditservice.events;

import net.sahmi.creditservice.entities.Channel;
import net.sahmi.creditservice.entities.CreditStatus;
import org.junit.jupiter.api.Test;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

class CreditEventTests {

    @Test
    void neChangePasEnPassantParLaTable() {
        CreditEvent event = new CreditEvent("e-1", "CR-1", "client1", Channel.TELEGRAM, CreditStatus.REFUSED,
                "Revenus insuffisants", Instant.parse("2027-01-02T09:00:00Z"), Instant.parse("2027-01-02T18:00:00Z"));

        assertThat(CreditEvent.from(event.toPendingEvent())).isEqualTo(event);
    }

}
