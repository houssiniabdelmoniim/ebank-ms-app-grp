package net.sahmi.creditservice.events;

import net.sahmi.creditservice.entities.CreditStatus;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

@Component
public class CreditEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(CreditEventPublisher.class);

    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final String requestedTopic;
    private final String decidedTopic;

    public CreditEventPublisher(KafkaTemplate<String, Object> kafkaTemplate,
                                @Value("${ebank.topics.credit-requested}") String requestedTopic,
                                @Value("${ebank.topics.credit-decided}") String decidedTopic) {
        this.kafkaTemplate = kafkaTemplate;
        this.requestedTopic = requestedTopic;
        this.decidedTopic = decidedTopic;
    }

    // Après le commit : un événement n'annonce jamais une demande qui n'est pas dans la base
    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void publish(CreditEvent event) {
        String topic = event.status() == CreditStatus.PENDING ? requestedTopic : decidedTopic;
        try {
            // La référence comme clé garde l'ordre des événements d'une même demande
            kafkaTemplate.send(topic, event.reference(), event).whenComplete((result, error) -> {
                if (error != null) logFailure(topic, event, error);
            });
        } catch (RuntimeException e) {
            // La demande est déjà enregistrée : une panne de Kafka ne doit pas renvoyer une erreur au client
            logFailure(topic, event, e);
        }
    }

    private void logFailure(String topic, CreditEvent event, Throwable error) {
        log.error("Événement {} non publié dans {} pour la demande {}", event.eventId(), topic, event.reference(), error);
    }

}
