package net.sahmi.creditservice.repository;

import net.sahmi.creditservice.entities.Channel;
import net.sahmi.creditservice.entities.CreditRequest;
import net.sahmi.creditservice.entities.CreditStatus;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;

import java.math.BigDecimal;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
class CreditRequestRepositoryTests {

    private static final Instant MATIN = Instant.parse("2027-01-02T09:00:00Z");
    private static final Instant SOIR = Instant.parse("2027-01-02T18:00:00Z");

    @Autowired
    private CreditRequestRepository repository;

    @Test
    void retrouveUneDemandeParSaReference() {
        repository.saveAndFlush(demande("CR-1", "client1", MATIN));

        assertThat(repository.findByReference("CR-1")).get()
                .satisfies(demande -> {
                    assertThat(demande.getAmount()).isEqualByComparingTo("50000");
                    assertThat(demande.getStatus()).isEqualTo(CreditStatus.PENDING);
                    assertThat(demande.getChannel()).isEqualTo(Channel.ANGULAR);
                });
        assertThat(repository.findByReference("CR-2")).isEmpty();
    }

    @Test
    void renvoieSeulementLesDemandesDuClientLaPlusRecenteDAbord() {
        repository.save(demande("CR-1", "client1", MATIN));
        repository.save(demande("CR-2", "client1", SOIR));
        repository.save(demande("CR-3", "client2", SOIR));

        assertThat(repository.findByCustomerIdOrderByRequestedAtDesc("client1"))
                .extracting(CreditRequest::getReference)
                .containsExactly("CR-2", "CR-1");
    }

    @Test
    void refuseDeuxDemandesAvecLaMemeReference() {
        repository.saveAndFlush(demande("CR-1", "client1", MATIN));

        assertThatThrownBy(() -> repository.saveAndFlush(demande("CR-1", "client2", SOIR)))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    private CreditRequest demande(String reference, String customerId, Instant requestedAt) {
        return CreditRequest.builder()
                .reference(reference).customerId(customerId)
                .amount(new BigDecimal("50000")).durationMonths(24)
                .channel(Channel.ANGULAR).status(CreditStatus.PENDING)
                .requestedAt(requestedAt)
                .build();
    }

}
