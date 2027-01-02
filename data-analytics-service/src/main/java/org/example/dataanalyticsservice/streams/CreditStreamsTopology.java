package org.example.dataanalyticsservice.streams;

import org.apache.kafka.common.serialization.Serdes;
import org.apache.kafka.common.utils.Bytes;
import org.apache.kafka.streams.StreamsBuilder;
import org.apache.kafka.streams.kstream.Consumed;
import org.apache.kafka.streams.kstream.Grouped;
import org.apache.kafka.streams.kstream.KTable;
import org.apache.kafka.streams.kstream.Materialized;
import org.apache.kafka.streams.state.KeyValueStore;
import org.example.dataanalyticsservice.model.CreditEvent;
import org.example.dataanalyticsservice.model.CreditState;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafkaStreams;
import org.springframework.kafka.support.serializer.JacksonJsonSerde;

import java.util.List;

@Configuration
@EnableKafkaStreams
public class CreditStreamsTopology {

    private static final Logger log = LoggerFactory.getLogger(CreditStreamsTopology.class);

    public static final String STORE = "credits-store";

    @Bean
    public KTable<String, CreditState> creditStates(StreamsBuilder builder,
                                                    @Value("${ebank.topics.credit-requested}") String requestedTopic,
                                                    @Value("${ebank.topics.credit-decided}") String decidedTopic) {
        var eventSerde = new JacksonJsonSerde<>(CreditEvent.class);
        var stateSerde = new JacksonJsonSerde<>(CreditState.class);

        KTable<String, CreditState> states = builder
                .stream(List.of(requestedTopic, decidedTopic),
                        Consumed.with(Serdes.String(), eventSerde))
                .filter((reference, event) -> event != null && event.status() != null)
                .groupByKey(Grouped.with(Serdes.String(), eventSerde))
                .aggregate(CreditState::empty,
                        (reference, event, state) -> state.apply(event),
                        Materialized.<String, CreditState, KeyValueStore<Bytes, byte[]>>as(STORE)
                                .withKeySerde(Serdes.String())
                                .withValueSerde(stateSerde));

        states.toStream().foreach((reference, state) ->
                log.info("Demande {} : {}", reference, state.status()));

        return states;
    }
}