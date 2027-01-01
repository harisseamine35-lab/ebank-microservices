package ma.mundiapolis.ebank.events;

import ma.mundiapolis.ebank.entities.Operation;
import ma.mundiapolis.ebank.repositories.OperationRepository;
import org.apache.kafka.clients.admin.NewTopic;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.kafka.config.TopicBuilder;
import org.springframework.kafka.core.KafkaTemplate;
import org.springframework.scheduling.annotation.Scheduled;

import java.util.concurrent.TimeUnit;

/**
 * Envoie dans Kafka les opérations déjà enregistrées en base.
 * Si Kafka est arrêté, l'opération reste « non publiée » et repart à l'essai suivant : rien n'est perdu.
 */
@Configuration
@ConditionalOnProperty(name = "ebank.publish-operations", matchIfMissing = true)
public class OperationPublisher {

    public static final String TOPIC = "operations-bancaires";
    private static final Logger log = LoggerFactory.getLogger(OperationPublisher.class);

    private final OperationRepository operations;
    private final KafkaTemplate<String, Object> kafka;

    public OperationPublisher(OperationRepository operations, KafkaTemplate<String, Object> kafka) {
        this.operations = operations;
        this.kafka = kafka;
    }

    @Bean
    NewTopic operationsTopic() {
        return TopicBuilder.name(TOPIC).partitions(3).replicas(1).build();
    }

    @Scheduled(fixedDelay = 1000)
    public void publish() {
        for (Operation operation : operations.findTop100ByPublishedFalseOrderById()) {
            try {
                // La clé est le numéro de compte : les opérations d'un compte restent dans l'ordre
                kafka.send(TOPIC, operation.getAccountId(), OperationEvent.of(operation)).get(10, TimeUnit.SECONDS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                return;
            } catch (Exception e) {
                log.warn("Kafka indisponible, nouvel essai plus tard ({})", e.getClass().getSimpleName());
                return;
            }
            operation.setPublished(true);
            operations.save(operation);
        }
    }
}
