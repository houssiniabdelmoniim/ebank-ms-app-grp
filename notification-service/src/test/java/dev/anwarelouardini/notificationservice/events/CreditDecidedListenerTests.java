package dev.anwarelouardini.notificationservice.events;

import dev.anwarelouardini.notificationservice.entities.Notification;
import dev.anwarelouardini.notificationservice.repository.NotificationRepository;
import dev.anwarelouardini.notificationservice.repository.ProcessedEventRepository;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;

import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

@SpringBootTest
@EmbeddedKafka(partitions = 1, topics = "credit-decided")
class CreditDecidedListenerTests {
    private static final String CUSTOMER_ID = "11111111-1111-4111-8111-111111111111";

    @Autowired
    private EmbeddedKafkaBroker broker;
    @Autowired
    private NotificationRepository notificationRepository;
    @Autowired
    private ProcessedEventRepository processedEventRepository;

    private KafkaTemplate<String, String> kafkaTemplate;

    @BeforeEach
    void setUp() {
        notificationRepository.deleteAll();
        processedEventRepository.deleteAll();
        kafkaTemplate = new KafkaTemplate<>(new DefaultKafkaProducerFactory<>(
                KafkaTestUtils.producerProps(broker), new StringSerializer(), new StringSerializer()));
    }

    @Test
    void creeUneNotificationPourUneDecision() {
        send("CR-1", decision(UUID.randomUUID().toString(), "CR-1", "REFUSED"));

        Notification notification = waitForNotifications(1).getFirst();
        assertThat(notification.getCustomerId()).isEqualTo(CUSTOMER_ID);
        assertThat(notification.getReference()).isEqualTo("CR-1");
        assertThat(notification.getStatus()).isEqualTo(CreditStatus.REFUSED);
        assertThat(notification.getReason()).isEqualTo("Motif de test");
    }

    @Test
    void ignoreUnEvenementRejoue() {
        String event = decision(UUID.randomUUID().toString(), "CR-1", "ACCEPTED");
        send("CR-1", event);
        send("CR-1", event);
        send("CR-2", decision(UUID.randomUUID().toString(), "CR-2", "ACCEPTED"));

        // La partition est lue dans l'ordre : quand CR-2 arrive, le rejeu de CR-1 est déjà passé
        assertThat(waitForNotifications(2)).extracting(Notification::getReference)
                .containsExactlyInAnyOrder("CR-1", "CR-2");
        assertThat(processedEventRepository.count()).isEqualTo(2);
    }

    @Test
    void continueApresUnMessageInvalide() {
        send("CR-1", "ceci n'est pas du JSON");
        send("CR-1", "{\"reference\":\"CR-1\"}");
        send("CR-2", decision(UUID.randomUUID().toString(), "CR-2", "ACCEPTED"));

        assertThat(waitForNotifications(1)).extracting(Notification::getReference).containsExactly("CR-2");
    }

    @Test
    void gardeLesMessagesInvalidesDansUnTopicAPart() {
        send("CR-8", "toujours pas du JSON");
        send("CR-9", "{\"reference\":\"CR-9\"}");

        Map<String, Object> properties = KafkaTestUtils.consumerProps(broker, "test-dlt", true);
        properties.put("auto.offset.reset", "earliest");
        var consumer = new DefaultKafkaConsumerFactory<>(properties,
                new StringDeserializer(), new StringDeserializer()).createConsumer();
        try (consumer) {
            consumer.subscribe(List.of("credit-decided-dlt"));
            Map<String, String> kept = new HashMap<>();
            await().untilAsserted(() -> {
                consumer.poll(Duration.ofMillis(200)).forEach(message -> kept.put(message.key(), message.value()));
                assertThat(kept).containsEntry("CR-8", "toujours pas du JSON").containsKey("CR-9");
            });
            assertThat(kept.get("CR-9")).contains("\"reference\":\"CR-9\"");
        }
    }

    private void send(String key, String value) {
        kafkaTemplate.send("credit-decided", key, value).join();
    }

    private List<Notification> waitForNotifications(int count) {
        await().untilAsserted(() -> assertThat(notificationRepository.count()).isGreaterThanOrEqualTo(count));
        return notificationRepository.findAll();
    }

    private String decision(String eventId, String reference, String status) {
        return """
                {"eventId":"%s","reference":"%s","customerId":"%s","channel":"ANGULAR","status":"%s",
                 "reason":"Motif de test","requestedAt":"2027-01-01T10:00:00Z","occurredAt":"2027-01-02T10:00:00Z"}
                """.formatted(eventId, reference, CUSTOMER_ID, status);
    }

}
