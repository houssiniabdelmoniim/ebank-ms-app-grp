package net.sahmi.creditservice.events;

import net.sahmi.creditservice.entities.Channel;
import net.sahmi.creditservice.entities.CreditRequest;
import net.sahmi.creditservice.entities.CreditStatus;
import net.sahmi.creditservice.entities.PendingEvent;
import net.sahmi.creditservice.repository.PendingEventRepository;
import net.sahmi.creditservice.service.CreditService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;
import org.springframework.kafka.KafkaException;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.math.BigDecimal;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

// Kafka est remplacé par un mock, pour choisir quand il répond et quand il est en panne
@DataJpaTest
@Import({CreditService.class, CreditEventPublisher.class})
class PendingEventPublishingTests {

    @Autowired
    private CreditService creditService;
    @Autowired
    private CreditEventPublisher publisher;
    @Autowired
    private PendingEventRepository repository;
    @MockitoBean
    private KafkaTemplate<String, Object> kafkaTemplate;

    @Test
    void enregistreUnEvenementPourLeDepotEtUnPourLaDecision() {
        CreditRequest demande = deposer();
        creditService.decide(demande.getReference(), CreditStatus.ACCEPTED, "Dossier complet");

        assertThat(repository.findTop100ByOrderByIdAsc())
                .extracting(PendingEvent::getStatus)
                .containsExactly(CreditStatus.PENDING, CreditStatus.ACCEPTED);
    }

    @Test
    void supprimeLEvenementQuandKafkaLARecu() {
        deposer();
        kafkaRepond();

        publisher.publishPendingEvents();

        assertThat(repository.findAll()).isEmpty();
    }

    @Test
    void gardeLEvenementQuandLEnvoiEchoue() {
        deposer();
        when(kafkaTemplate.send(any(), any(), any()))
                .thenReturn(CompletableFuture.failedFuture(new KafkaException("panne")));

        publisher.publishPendingEvents();

        assertThat(repository.findAll()).hasSize(1);
    }

    @Test
    void renvoieLeMemeEvenementApresLaPanne() {
        deposer();
        when(kafkaTemplate.send(any(), any(), any())).thenThrow(new KafkaException("panne"));
        publisher.publishPendingEvents();
        reset(kafkaTemplate);
        kafkaRepond();

        String eventId = repository.findAll().getFirst().getEventId();
        publisher.publishPendingEvents();

        assertThat(envoyes(1)).extracting(CreditEvent::eventId).containsExactly(eventId);
        assertThat(repository.findAll()).isEmpty();
    }

    @Test
    void sArreteAuPremierEchecPourGarderLOrdre() {
        CreditRequest premiere = deposer();
        deposer();
        when(kafkaTemplate.send(any(), any(), any())).thenThrow(new KafkaException("panne"));

        publisher.publishPendingEvents();

        assertThat(envoyes(1)).extracting(CreditEvent::reference).containsExactly(premiere.getReference());
        assertThat(repository.findAll()).hasSize(2);
    }

    private CreditRequest deposer() {
        return creditService.submit("client1", new BigDecimal("50000"), 24, Channel.ANGULAR);
    }

    private void kafkaRepond() {
        when(kafkaTemplate.send(any(), any(), any())).thenReturn(CompletableFuture.completedFuture(null));
    }

    private List<CreditEvent> envoyes(int nombre) {
        ArgumentCaptor<Object> events = ArgumentCaptor.forClass(Object.class);
        verify(kafkaTemplate, times(nombre)).send(eq("credit-requested"), any(), events.capture());
        return events.getAllValues().stream().map(CreditEvent.class::cast).toList();
    }

}
