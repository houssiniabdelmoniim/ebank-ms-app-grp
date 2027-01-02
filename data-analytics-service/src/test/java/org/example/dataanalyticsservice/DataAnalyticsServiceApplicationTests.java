package org.example.dataanalyticsservice;

import org.apache.kafka.streams.KafkaStreams;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.kafka.config.StreamsBuilderFactoryBean;
import org.springframework.kafka.test.context.EmbeddedKafka;

import java.time.Duration;

import static org.assertj.core.api.Assertions.assertThat;
import static org.awaitility.Awaitility.await;

// Comme sur un Kafka neuf : aucun topic n'existe avant le démarrage du service
@SpringBootTest
@EmbeddedKafka(partitions = 1)
class DataAnalyticsServiceApplicationTests {

    @Autowired
    private StreamsBuilderFactoryBean streams;

    @Test
    void demarreMemeSiLesTopicsNExistentPas() {
        await().atMost(Duration.ofSeconds(30)).untilAsserted(() ->
                assertThat(streams.getKafkaStreams().state()).isEqualTo(KafkaStreams.State.RUNNING));
    }

}
