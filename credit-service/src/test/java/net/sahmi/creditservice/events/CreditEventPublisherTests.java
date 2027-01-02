package net.sahmi.creditservice.events;

import com.jayway.jsonpath.JsonPath;
import net.sahmi.creditservice.entities.Channel;
import net.sahmi.creditservice.entities.CreditRequest;
import net.sahmi.creditservice.entities.CreditStatus;
import net.sahmi.creditservice.service.CreditService;
import org.apache.kafka.clients.consumer.Consumer;
import org.apache.kafka.clients.consumer.ConsumerRecord;
import org.apache.kafka.common.serialization.StringDeserializer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.core.DefaultKafkaConsumerFactory;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.transaction.support.TransactionTemplate;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest
@EmbeddedKafka(partitions = 1, topics = {"credit-requested", "credit-decided"})
class CreditEventPublisherTests {

    @Autowired
    private EmbeddedKafkaBroker broker;
    @Autowired
    private CreditService creditService;
    @Autowired
    private TransactionTemplate transactionTemplate;

    private Consumer<String, String> consumer;

    @BeforeEach
    void setUp() {
        consumer = new DefaultKafkaConsumerFactory<>(
                KafkaTestUtils.consumerProps(broker, UUID.randomUUID().toString(), false),
                new StringDeserializer(), new StringDeserializer()).createConsumer();
    }

    @AfterEach
    void tearDown() {
        consumer.close();
    }

    @Test
    void publieLeDepotPuisLaDecision() {
        listenFromNowOn("credit-requested", "credit-decided");

        CreditRequest demande = deposer();
        ConsumerRecord<String, String> depot = KafkaTestUtils.getSingleRecord(consumer, "credit-requested");
        creditService.decide(demande.getReference(), CreditStatus.REFUSED, "Revenus insuffisants");
        ConsumerRecord<String, String> decision = KafkaTestUtils.getSingleRecord(consumer, "credit-decided");

        assertThat(depot.key()).isEqualTo(demande.getReference());
        assertThat(field(depot, "reference")).isEqualTo(demande.getReference());
        assertThat(field(depot, "customerId")).isEqualTo("client1");
        assertThat(field(depot, "channel")).isEqualTo("TELEGRAM");
        assertThat(field(depot, "status")).isEqualTo("PENDING");
        assertThat(field(depot, "reason")).isNull();
        assertThat(field(depot, "occurredAt")).isEqualTo(field(depot, "requestedAt"));

        assertThat(decision.key()).isEqualTo(demande.getReference());
        assertThat(field(decision, "customerId")).isEqualTo("client1");
        assertThat(field(decision, "status")).isEqualTo("REFUSED");
        assertThat(field(decision, "reason")).isEqualTo("Revenus insuffisants");
        assertThat(Instant.parse(field(decision, "occurredAt")))
                .isAfterOrEqualTo(Instant.parse(field(decision, "requestedAt")));

        assertThat(UUID.fromString(field(depot, "eventId"))).isNotEqualTo(UUID.fromString(field(decision, "eventId")));
        assertThat(depot.headers().lastHeader("__TypeId__")).isNull();
    }

    @Test
    void nePublieRienSiLaTransactionEstAnnulee() {
        listenFromNowOn("credit-requested");

        transactionTemplate.executeWithoutResult(transaction -> {
            deposer();
            transaction.setRollbackOnly();
        });
        CreditRequest enregistree = deposer();

        // Un seul message arrive, celui de la demande enregistrée
        assertThat(KafkaTestUtils.getSingleRecord(consumer, "credit-requested").key())
                .isEqualTo(enregistree.getReference());
    }

    private void listenFromNowOn(String... topics) {
        broker.consumeFromEmbeddedTopics(consumer, true, topics);
    }

    private CreditRequest deposer() {
        return creditService.submit("client1", new BigDecimal("50000"), 24, Channel.TELEGRAM);
    }

    private String field(ConsumerRecord<String, String> message, String name) {
        return JsonPath.read(message.value(), "$." + name);
    }

}
