package org.example.dataanalyticsservice.web;

import org.apache.kafka.common.serialization.StringSerializer;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.test.EmbeddedKafkaBroker;
import org.springframework.kafka.test.context.EmbeddedKafka;
import org.springframework.kafka.test.utils.KafkaTestUtils;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Duration;

import static org.awaitility.Awaitility.await;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@EmbeddedKafka(partitions = 1)
class AnalyticsControllerTests {

    @Autowired
    private MockMvc mockMvc;
    @Autowired
    private EmbeddedKafkaBroker broker;

    @Test
    void compteUneDemandeUneSeuleFois() {
        var kafka = new KafkaTemplate<>(new DefaultKafkaProducerFactory<>(
                KafkaTestUtils.producerProps(broker), new StringSerializer(), new StringSerializer()));
        kafka.send("credit-requested", "CR-1", event("CR-1", "PENDING", "2027-01-01T10:00:00Z")).join();
        kafka.send("credit-requested", "CR-2", event("CR-2", "PENDING", "2027-01-01T10:00:00Z")).join();
        kafka.send("credit-decided", "CR-1", event("CR-1", "ACCEPTED", "2027-01-01T13:00:00Z")).join();
        kafka.send("credit-decided", "CR-1", event("CR-1", "ACCEPTED", "2027-01-01T13:00:00Z")).join();

        await().atMost(Duration.ofSeconds(30)).untilAsserted(() ->
                mockMvc.perform(get("/analytics/credits"))
                        .andExpect(status().isOk())
                        .andExpect(jsonPath("$.pending").value(1))
                        .andExpect(jsonPath("$.accepted").value(1))
                        .andExpect(jsonPath("$.refused").value(0))
                        .andExpect(jsonPath("$.averageDelayHours").value(3.0)));
    }

    private String event(String reference, String status, String occurredAt) {
        return """
                {"eventId":"evt-%s-%s","reference":"%s","customerId":"client","channel":"ANGULAR","status":"%s",
                 "reason":null,"requestedAt":"2027-01-01T10:00:00Z","occurredAt":"%s"}
                """.formatted(reference, status, reference, status, occurredAt);
    }

}
