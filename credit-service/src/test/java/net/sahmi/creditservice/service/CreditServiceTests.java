package net.sahmi.creditservice.service;

import net.sahmi.creditservice.entities.Channel;
import net.sahmi.creditservice.entities.CreditRequest;
import net.sahmi.creditservice.entities.CreditStatus;
import net.sahmi.creditservice.exceptions.CreditAlreadyDecidedException;
import net.sahmi.creditservice.exceptions.CreditRequestNotFoundException;
import net.sahmi.creditservice.exceptions.InvalidCreditRequestException;
import net.sahmi.creditservice.repository.CreditRequestRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.boot.jpa.test.autoconfigure.TestEntityManager;
import org.springframework.context.annotation.Import;
import org.springframework.orm.ObjectOptimisticLockingFailureException;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@DataJpaTest
@Import(CreditService.class)
class CreditServiceTests {

    @Autowired
    private CreditService creditService;
    @Autowired
    private CreditRequestRepository repository;
    @Autowired
    private TestEntityManager entityManager;

    @Test
    void deposeUneDemandeEnAttente() {
        CreditRequest demande = creditService.submit("client1", new BigDecimal("50000"), 24, Channel.TELEGRAM);

        assertThat(demande.getReference()).matches("CR-[0-9A-F]{10}");
        assertThat(demande.getCustomerId()).isEqualTo("client1");
        assertThat(demande.getChannel()).isEqualTo(Channel.TELEGRAM);
        assertThat(demande.getStatus()).isEqualTo(CreditStatus.PENDING);
        assertThat(demande.getRequestedAt()).isNotNull();
        assertThat(demande.getReason()).isNull();
        assertThat(demande.getDecidedAt()).isNull();
    }

    @ParameterizedTest
    @CsvSource({"1000, 6", "1000000, 120", "2500.50, 12"})
    void accepteLesValeursLimites(BigDecimal montant, int duree) {
        assertThat(creditService.submit("client1", montant, duree, Channel.ANGULAR).getId()).isNotNull();
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"-5000", "0", "999.99", "1000000.01", "1500.555"})
    void refuseUnMontantInvalide(BigDecimal montant) {
        assertThatThrownBy(() -> creditService.submit("client1", montant, 24, Channel.ANGULAR))
                .isInstanceOf(InvalidCreditRequestException.class).hasMessageContaining("montant");
        assertThat(repository.count()).isZero();
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(ints = {-12, 0, 5, 121})
    void refuseUneDureeInvalide(Integer duree) {
        assertThatThrownBy(() -> creditService.submit("client1", new BigDecimal("50000"), duree, Channel.ANGULAR))
                .isInstanceOf(InvalidCreditRequestException.class).hasMessageContaining("durée");
        assertThat(repository.count()).isZero();
    }

    @ParameterizedTest
    @EnumSource(value = CreditStatus.class, names = {"ACCEPTED", "REFUSED"})
    void enregistreLaDecisionEtSonMotif(CreditStatus decision) {
        String reference = deposer("client1").getReference();

        creditService.decide(reference, decision, "  Dossier étudié  ");
        entityManager.flush();
        entityManager.clear();

        CreditRequest demande = repository.findByReference(reference).orElseThrow();
        assertThat(demande.getStatus()).isEqualTo(decision);
        assertThat(demande.getReason()).isEqualTo("Dossier étudié");
        assertThat(demande.getDecidedAt()).isNotNull();
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void refuseUneDecisionSansMotif(String motif) {
        CreditRequest demande = deposer("client1");

        assertThatThrownBy(() -> creditService.decide(demande.getReference(), CreditStatus.REFUSED, motif))
                .isInstanceOf(InvalidCreditRequestException.class).hasMessageContaining("motif");
        assertThat(demande.getStatus()).isEqualTo(CreditStatus.PENDING);
    }

    @ParameterizedTest
    @NullSource
    @EnumSource(value = CreditStatus.class, names = "PENDING")
    void refuseUneDecisionQuiNEnEstPasUne(CreditStatus decision) {
        String reference = deposer("client1").getReference();

        assertThatThrownBy(() -> creditService.decide(reference, decision, "Motif"))
                .isInstanceOf(InvalidCreditRequestException.class).hasMessageContaining("décision");
    }

    @Test
    void neChangePlusUneDemandeDejaTraitee() {
        CreditRequest demande = deposer("client1");
        creditService.decide(demande.getReference(), CreditStatus.ACCEPTED, "Dossier complet");

        assertThatThrownBy(() -> creditService.decide(demande.getReference(), CreditStatus.REFUSED, "Autre avis"))
                .isInstanceOf(CreditAlreadyDecidedException.class);
        assertThat(demande.getStatus()).isEqualTo(CreditStatus.ACCEPTED);
        assertThat(demande.getReason()).isEqualTo("Dossier complet");
    }

    @Test
    void refuseDeuxDecisionsEnMemeTemps() {
        CreditRequest copieAncienne = deposer("client1");
        entityManager.flush();
        entityManager.clear();
        creditService.decide(copieAncienne.getReference(), CreditStatus.ACCEPTED, "Dossier complet");
        entityManager.flush();
        entityManager.clear();

        copieAncienne.setStatus(CreditStatus.REFUSED);
        assertThatThrownBy(() -> repository.saveAndFlush(copieAncienne))
                .isInstanceOf(ObjectOptimisticLockingFailureException.class);
    }

    @Test
    void signaleUneReferenceInconnue() {
        assertThatThrownBy(() -> creditService.decide("CR-INCONNUE", CreditStatus.ACCEPTED, "Motif"))
                .isInstanceOf(CreditRequestNotFoundException.class);
    }

    @Test
    void separeLesDemandesDesClients() {
        CreditRequest demande1 = deposer("client1");
        CreditRequest demande2 = deposer("client2");

        assertThat(creditService.findByCustomer("client1")).containsExactly(demande1);
        assertThat(creditService.findAll()).containsExactlyInAnyOrder(demande1, demande2);
    }

    @Test
    void cacheUneDemandeAUnAutreClient() {
        CreditRequest demande = deposer("client1");

        assertThat(creditService.findByReferenceForCustomer(demande.getReference(), "client1")).isEqualTo(demande);
        assertThatThrownBy(() -> creditService.findByReferenceForCustomer(demande.getReference(), "client2"))
                .isInstanceOf(CreditRequestNotFoundException.class);
    }

    private CreditRequest deposer(String customerId) {
        return creditService.submit(customerId, new BigDecimal("50000"), 24, Channel.ANGULAR);
    }

}
