package ma.mundiapolis.analytics;

import ma.mundiapolis.analytics.model.Totals;
import ma.mundiapolis.analytics.streams.OperationsTopology;
import org.apache.kafka.common.serialization.StringSerializer;
import org.apache.kafka.streams.StreamsBuilder;
import org.apache.kafka.streams.StreamsConfig;
import org.apache.kafka.streams.TopologyTestDriver;
import org.junit.jupiter.api.Test;

import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;

/** Teste le calcul sans serveur Kafka. */
class OperationsTopologyTest {

    private static String event(int id, String account, String type, String amount, String day) {
        return """
                {"operationId":%d,"accountId":"%s","type":"%s","amount":%s,"date":"%sT10:00:00"}"""
                .formatted(id, account, type, amount, day);
    }

    @Test
    void cumuleParCompteEtParJourSansCompterDeuxFois() {
        StreamsBuilder builder = new StreamsBuilder();
        new OperationsTopology().build(builder);
        Properties config = new Properties();
        config.put(StreamsConfig.APPLICATION_ID_CONFIG, "test");
        config.put(StreamsConfig.BOOTSTRAP_SERVERS_CONFIG, "aucun:9092");

        try (TopologyTestDriver driver = new TopologyTestDriver(builder.build(), config)) {
            var topic = driver.createInputTopic(OperationsTopology.TOPIC, new StringSerializer(), new StringSerializer());
            topic.pipeInput("CC-1", event(1, "CC-1", "CREDIT", "100.50", "2026-12-01"));
            topic.pipeInput("CC-1", event(2, "CC-1", "DEBIT", "40", "2026-12-01"));
            topic.pipeInput("CC-1", event(3, "CC-1", "DEBIT", "5", "2026-12-02"));
            topic.pipeInput("CC-1", event(2, "CC-1", "DEBIT", "40", "2026-12-01")); // doublon

            var store = driver.<String, Totals>getKeyValueStore(OperationsTopology.STORE);
            Totals first = store.get("CC-1|2026-12-01");
            assertEquals(2, first.count());
            assertEquals(0, first.credits().compareTo(new java.math.BigDecimal("100.5")));
            assertEquals(0, first.debits().compareTo(new java.math.BigDecimal("40")));
            assertEquals(1, store.get("CC-1|2026-12-02").count());
        }
    }
}
