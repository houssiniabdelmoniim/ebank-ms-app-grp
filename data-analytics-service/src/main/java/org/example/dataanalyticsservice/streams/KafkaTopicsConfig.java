package org.example.dataanalyticsservice.streams;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

// Kafka Streams s'arrête si un topic n'existe pas : on les crée avant, et un topic existant n'est pas modifié
@Configuration
public class KafkaTopicsConfig {

    @Bean
    NewTopic creditRequestedTopic(@Value("${ebank.topics.credit-requested}") String topic) {
        return TopicBuilder.name(topic).build();
    }

    @Bean
    NewTopic creditDecidedTopic(@Value("${ebank.topics.credit-decided}") String topic) {
        return TopicBuilder.name(topic).build();
    }

}
