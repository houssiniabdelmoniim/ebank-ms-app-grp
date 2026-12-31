package org.example.dataanalyticsservice.streams;

import org.apache.kafka.common.serialization.Serdes;
import org.apache.kafka.streams.StreamsBuilder;
import org.apache.kafka.streams.kstream.Consumed;
import org.apache.kafka.streams.kstream.KStream;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafkaStreams;

import java.util.List;

@Configuration
@EnableKafkaStreams
public class CreditStreamsTopology {

    @Bean
    public KStream<String, String> creditEvents(StreamsBuilder builder) {
        KStream<String, String> events = builder.stream(
                List.of("credit-requested", "credit-decided"),
                Consumed.with(Serdes.String(), Serdes.String()));

        events.foreach((key, value) ->
                System.out.println("Received: key=" + key + " value=" + value));

        return events;
    }
}