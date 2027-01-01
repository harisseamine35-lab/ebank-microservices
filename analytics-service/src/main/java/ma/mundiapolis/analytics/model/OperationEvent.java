package ma.mundiapolis.analytics.model;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/** Événement publié par ebank-service. */
public record OperationEvent(Long operationId, String accountId, String type, BigDecimal amount, LocalDateTime date) {

    /** Une statistique par compte et par jour : « CC-1|2026-12-05 ». */
    public String accountAndDay() {
        return accountId + "|" + date.toLocalDate();
    }
}
