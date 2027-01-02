package net.sahmi.creditservice.events;

import net.sahmi.creditservice.entities.CreditStatus;
import net.sahmi.creditservice.entities.PendingEvent;
import net.sahmi.creditservice.repository.PendingEventRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.event.EventListener;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.util.concurrent.ExecutionException;

@Component
public class CreditEventPublisher {

    private static final Logger log = LoggerFactory.getLogger(CreditEventPublisher.class);

    private final PendingEventRepository pendingEventRepository;
    private final KafkaTemplate<String, Object> kafkaTemplate;
    private final String requestedTopic;
    private final String decidedTopic;

    public CreditEventPublisher(PendingEventRepository pendingEventRepository,
                                KafkaTemplate<String, Object> kafkaTemplate,
                                @Value("${ebank.topics.credit-requested}") String requestedTopic,
                                @Value("${ebank.topics.credit-decided}") String decidedTopic) {
        this.pendingEventRepository = pendingEventRepository;
        this.kafkaTemplate = kafkaTemplate;
        this.requestedTopic = requestedTopic;
        this.decidedTopic = decidedTopic;
    }

    // Dans la même transaction que la demande : les deux sont enregistrés, ou aucun des deux
    @EventListener
    public void record(CreditEvent event) {
        pendingEventRepository.save(event.toPendingEvent());
    }

    // Une ligne est supprimée seulement quand Kafka a confirmé la réception.
    // Un arrêt entre les deux renvoie l'événement : les autres services reconnaissent le doublon à son eventId.
    @Scheduled(fixedDelay = 1000)
    public void publishPendingEvents() {
        for (PendingEvent pendingEvent : pendingEventRepository.findTop100ByOrderByIdAsc()) {
            // On s'arrête au premier échec pour garder l'ordre, et on réessaie au prochain passage
            if (!send(CreditEvent.from(pendingEvent))) return;
            pendingEventRepository.delete(pendingEvent);
        }
    }

    private boolean send(CreditEvent event) {
        String topic = event.status() == CreditStatus.PENDING ? requestedTopic : decidedTopic;
        try {
            // La référence comme clé garde l'ordre des événements d'une même demande
            kafkaTemplate.send(topic, event.reference(), event).get();
            return true;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException | RuntimeException e) {
            log.warn("Événement {} non publié dans {} pour la demande {}, nouvel essai prévu : {}",
                    event.eventId(), topic, event.reference(), e.getMessage());
        }
        return false;
    }

}
