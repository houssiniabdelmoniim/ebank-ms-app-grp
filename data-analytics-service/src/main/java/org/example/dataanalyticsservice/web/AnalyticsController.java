package org.example.dataanalyticsservice.web;

import org.apache.kafka.streams.KafkaStreams;
import org.apache.kafka.streams.StoreQueryParameters;
import org.apache.kafka.streams.state.QueryableStoreTypes;
import org.example.dataanalyticsservice.model.CreditState;
import org.example.dataanalyticsservice.model.CreditStats;
import org.example.dataanalyticsservice.streams.CreditStreamsTopology;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.config.StreamsBuilderFactoryBean;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneOffset;

@RestController
public class AnalyticsController {

    private final StreamsBuilderFactoryBean factory;

    public AnalyticsController(StreamsBuilderFactoryBean factory) {
        this.factory = factory;
    }

    @GetMapping("/analytics/credits")
    public CreditStats stats(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to) {

        if (from != null && to != null && to.isBefore(from)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "'to' is before 'from'");
        }
        KafkaStreams streams = factory.getKafkaStreams();
        if (streams == null || streams.state() != KafkaStreams.State.RUNNING) {
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Statistics not ready yet");
        }

        var store = streams.store(StoreQueryParameters.fromNameAndType(
                CreditStreamsTopology.STORE,
                QueryableStoreTypes.<String, CreditState>keyValueStore()));

        long pending = 0, accepted = 0, refused = 0, decided = 0, totalMinutes = 0;

        try (var all = store.all()) {
            while (all.hasNext()) {
                CreditState credit = all.next().value;
                if (!inPeriod(credit, from, to)) continue;

                switch (credit.status()) {
                    case "EN_ATTENTE" -> pending++;
                    case "ACCEPTEE" -> accepted++;
                    case "REFUSEE" -> refused++;
                    default -> { }
                }
                if (credit.decided() && credit.requestedAt() != null && credit.decidedAt() != null) {
                    totalMinutes += Duration.between(credit.requestedAt(), credit.decidedAt()).toMinutes();
                    decided++;
                }
            }
        }
        double averageHours = decided == 0 ? 0 : totalMinutes / 60.0 / decided;
        return new CreditStats(pending, accepted, refused, averageHours);
    }

    private boolean inPeriod(CreditState credit, LocalDate from, LocalDate to) {
        if (from == null && to == null) return true;
        if (credit.requestedAt() == null) return false;
        LocalDate day = credit.requestedAt().atZone(ZoneOffset.UTC).toLocalDate();
        return (from == null || !day.isBefore(from)) && (to == null || !day.isAfter(to));
    }
}