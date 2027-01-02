package dev.anwarelouardini.notificationservice.events;

import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.TopicPartition;
import org.apache.kafka.common.serialization.ByteArraySerializer;
import org.apache.kafka.common.serialization.StringSerializer;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.kafka.autoconfigure.KafkaProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.DefaultKafkaProducerFactory;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.kafka.core.ProducerFactory;
import org.springframework.kafka.listener.DeadLetterPublishingRecoverer;
import org.springframework.kafka.listener.DefaultErrorHandler;
import org.springframework.kafka.support.serializer.DelegatingByTypeSerializer;
import org.springframework.kafka.support.serializer.JacksonJsonSerializer;
import org.springframework.util.backoff.FixedBackOff;

import java.util.Map;

@Configuration
public class KafkaConfig {
    private static final long MAX_RETRIES = 30;
    private static final String DEAD_LETTER_SUFFIX = "-dlt";

    @Bean
    NewTopic deadLetterTopic(@Value("${ebank.topics.credit-decided}") String topic) {
        return TopicBuilder.name(topic + DEAD_LETTER_SUFFIX).build();
    }

    // Un message illisible est gardé tel quel (byte[]), un événement lu est réécrit en JSON
    @Bean
    ProducerFactory<Object, Object> deadLetterProducerFactory(KafkaProperties properties) {
        DefaultKafkaProducerFactory<Object, Object> factory = new DefaultKafkaProducerFactory<>(properties.buildProducerProperties());
        factory.setKeySerializer(new DelegatingByTypeSerializer(Map.of(String.class, new StringSerializer())));
        factory.setValueSerializer(new DelegatingByTypeSerializer(Map.of(
                byte[].class, new ByteArraySerializer(),
                CreditDecidedEvent.class, new JacksonJsonSerializer<>())));
        return factory;
    }

    // Une décision impossible à traiter n'est pas perdue : elle attend dans credit-decided-dlt
    @Bean
    DefaultErrorHandler kafkaErrorHandler(ProducerFactory<Object, Object> deadLetterProducerFactory,
                                          @Value("${ebank.retry-interval-ms:2000}") long retryInterval) {
        var deadLetters = new DeadLetterPublishingRecoverer(new KafkaTemplate<>(deadLetterProducerFactory),
                (message, error) -> new TopicPartition(message.topic() + DEAD_LETTER_SUFFIX, -1));
        DefaultErrorHandler errorHandler = new DefaultErrorHandler(deadLetters, new FixedBackOff(retryInterval, MAX_RETRIES));
        // Un événement incomplet le restera : inutile de réessayer
        errorHandler.addNotRetryableExceptions(IllegalArgumentException.class);
        return errorHandler;
    }

}
