package ma.mundiapolis.analytics.streams;

import ma.mundiapolis.analytics.model.OperationEvent;
import ma.mundiapolis.analytics.model.Totals;
import org.apache.kafka.clients.admin.NewTopic;
import org.apache.kafka.common.serialization.Serde;
import org.apache.kafka.common.serialization.Serdes;
import org.apache.kafka.common.utils.Bytes;
import org.apache.kafka.streams.KeyValue;
import org.apache.kafka.streams.StreamsBuilder;
import org.apache.kafka.streams.kstream.Consumed;
import org.apache.kafka.streams.kstream.Grouped;
import org.apache.kafka.streams.kstream.Materialized;
import org.apache.kafka.streams.state.KeyValueStore;
import org.apache.kafka.streams.state.Stores;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.annotation.EnableKafkaStreams;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.support.serializer.JsonSerde;

/** Calcul en continu avec Kafka Streams. */
@Configuration
@EnableKafkaStreams
public class OperationsTopology {

    public static final String TOPIC = "operations-bancaires";
    public static final String STORE = "totaux-par-compte-et-jour";

    /** Kafka Streams s'arrête si le topic n'existe pas : on le crée s'il manque. */
    @Bean
    NewTopic operationsTopic() {
        return TopicBuilder.name(TOPIC).partitions(3).replicas(1).build();
    }

    @Autowired
    public void build(StreamsBuilder builder) {
        Serde<String> text = Serdes.String();
        Serde<OperationEvent> event = new JsonSerde<>(OperationEvent.class).ignoreTypeHeaders().noTypeInfo();
        Serde<Totals> totals = new JsonSerde<>(Totals.class).ignoreTypeHeaders().noTypeInfo();

        builder.stream(TOPIC, Consumed.with(text, event))
                // 1. Ranger chaque opération sous son numéro : un événement reçu deux fois remplace le premier
                .selectKey((account, e) -> e.operationId().toString())
                .toTable(memory("operations", event))
                // 2. Regrouper par compte et par jour
                .groupBy((id, e) -> KeyValue.pair(e.accountAndDay(), e), Grouped.with(text, event))
                // 3. Mettre à jour le nombre et les montants cumulés
                .aggregate(() -> Totals.ZERO,
                        (key, e, t) -> t.plus(e),
                        (key, e, t) -> t.minus(e),
                        memory(STORE, totals));
    }

    /** Stockage en mémoire, sauvegardé dans Kafka et rechargé au démarrage. */
    private <V> Materialized<String, V, KeyValueStore<Bytes, byte[]>> memory(String name, Serde<V> serde) {
        return Materialized.<String, V>as(Stores.inMemoryKeyValueStore(name))
                .withKeySerde(Serdes.String()).withValueSerde(serde);
    }
}
