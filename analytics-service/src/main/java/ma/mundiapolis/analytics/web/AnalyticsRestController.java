package ma.mundiapolis.analytics.web;

import ma.mundiapolis.analytics.model.Totals;
import ma.mundiapolis.analytics.streams.OperationsTopology;
import org.apache.kafka.streams.KafkaStreams;
import org.apache.kafka.streams.StoreQueryParameters;
import org.apache.kafka.streams.errors.InvalidStateStoreException;
import org.apache.kafka.streams.state.QueryableStoreTypes;
import org.apache.kafka.streams.state.ReadOnlyKeyValueStore;
import org.springframework.http.HttpStatus;
import org.springframework.kafka.config.StreamsBuilderFactoryBean;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Lit les statistiques calculées par Kafka Streams. Réservé au conseiller. */
@RestController
@PreAuthorize("hasRole('CONSEILLER')")
public class AnalyticsRestController {

    public record Line(String name, long count, java.math.BigDecimal debits, java.math.BigDecimal credits) {
    }

    public record Report(Totals total, List<Line> byAccount, List<Line> byDay) {
    }

    private final StreamsBuilderFactoryBean streams;

    public AnalyticsRestController(StreamsBuilderFactoryBean streams) {
        this.streams = streams;
    }

    @GetMapping("/analytics/operations")
    public Report operations(@RequestParam(required = false) LocalDate from,
                             @RequestParam(required = false) LocalDate to) {
        Map<String, Totals> accounts = new TreeMap<>();
        Map<String, Totals> days = new TreeMap<>();
        Totals total = Totals.ZERO;
        try (var entries = store().all()) {
            while (entries.hasNext()) {
                var entry = entries.next();
                String[] key = entry.key.split("\\|");
                LocalDate day = LocalDate.parse(key[1]);
                if (from != null && day.isBefore(from) || to != null && day.isAfter(to)) continue;
                accounts.merge(key[0], entry.value, Totals::plus);
                days.merge(key[1], entry.value, Totals::plus);
                total = total.plus(entry.value);
            }
        }
        return new Report(total, lines(accounts), lines(days));
    }

    private ReadOnlyKeyValueStore<String, Totals> store() {
        KafkaStreams kafkaStreams = streams.getKafkaStreams();
        try {
            if (kafkaStreams != null) {
                return kafkaStreams.store(StoreQueryParameters.fromNameAndType(
                        OperationsTopology.STORE, QueryableStoreTypes.keyValueStore()));
            }
        } catch (InvalidStateStoreException ignored) {
            // Kafka Streams démarre encore ou Kafka est arrêté
        }
        throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE, "Les statistiques ne sont pas encore prêtes");
    }

    private List<Line> lines(Map<String, Totals> totals) {
        return totals.entrySet().stream()
                .map(e -> new Line(e.getKey(), e.getValue().count(), e.getValue().debits(), e.getValue().credits()))
                .toList();
    }
}
