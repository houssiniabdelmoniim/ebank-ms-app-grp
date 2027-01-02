package net.sahmi.creditservice.events;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.support.ProducerListener;

@Configuration
public class KafkaLogConfig {

    // Par défaut, Spring écrit chaque échec dans le journal avec les données du client.
    // CreditEventPublisher écrit déjà un message court.
    @Bean
    ProducerListener<Object, Object> producerListener() {
        return new ProducerListener<>() { };
    }

}
