package net.sahmi.creditservice.repository;

import net.sahmi.creditservice.entities.Channel;
import net.sahmi.creditservice.entities.CreditStatus;
import net.sahmi.creditservice.entities.PendingEvent;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
class PendingEventRepositoryTests {

    private static final Instant MATIN = Instant.parse("2027-01-02T09:00:00Z");

    @Autowired
    private PendingEventRepository repository;

    @Test
    void renvoieLesEvenementsDansLOrdreDEnregistrement() {
        repository.save(evenement("e-2", CreditStatus.PENDING));
        repository.save(evenement("e-1", CreditStatus.ACCEPTED));

        assertThat(repository.findTop100ByOrderByIdAsc())
                .extracting(PendingEvent::getEventId)
                .containsExactly("e-2", "e-1");
    }

    @Test
    void refuseDeuxFoisLeMemeEvenement() {
        repository.saveAndFlush(evenement("e-1", CreditStatus.PENDING));

        assertThatThrownBy(() -> repository.saveAndFlush(evenement("e-1", CreditStatus.PENDING)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private PendingEvent evenement(String eventId, CreditStatus status) {
        return PendingEvent.builder()
                .eventId(eventId).reference("CR-1").customerId("client1")
                .channel(Channel.ANGULAR).status(status)
                .requestedAt(MATIN).occurredAt(MATIN)
                .build();
    }

}
