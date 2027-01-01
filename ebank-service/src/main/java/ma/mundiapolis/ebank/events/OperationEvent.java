package ma.mundiapolis.ebank.events;

import ma.mundiapolis.ebank.entities.Operation;
import ma.mundiapolis.ebank.entities.OperationType;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Message envoyé dans Kafka (en JSON) pour chaque opération. */
public record OperationEvent(Long operationId, String accountId, OperationType type,
                             BigDecimal amount, LocalDateTime date) {

    static OperationEvent of(Operation o) {
        return new OperationEvent(o.getId(), o.getAccountId(), o.getType(), o.getAmount(), o.getDate());
    }
}
