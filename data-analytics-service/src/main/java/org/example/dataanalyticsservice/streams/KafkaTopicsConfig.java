package org.example.dataanalyticsservice.streams;

import org.apache.kafka.clients.admin.NewTopic;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;

// Kafka Streams s'arrête si un topic n'existe pas : on les crée avant, et un topic existant n'est pas modifié
@Configuration
public class KafkaTopicsConfig {

    @Bean
    NewTopic creditRequestedTopic() {
        return TopicBuilder.name("credit-requested").build();
    }

    @Bean
    NewTopic creditDecidedTopic() {
        return TopicBuilder.name("credit-decided").build();
    }

}
