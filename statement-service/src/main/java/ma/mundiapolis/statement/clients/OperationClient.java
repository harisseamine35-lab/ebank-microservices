package ma.mundiapolis.statement.clients;

import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;

/** Lit les opérations d'un mois dans ebank-service. */
@FeignClient(name = "ebank-service")
public interface OperationClient {

    record Operation(String type, BigDecimal amount, BigDecimal balanceAfter, String label, LocalDateTime date) {
    }

    /** Un compte avec au moins une opération pendant le mois. */
    record AccountMonth(String accountId, Long customerId, List<Operation> operations) {
    }

    @GetMapping("/internal/operations")
    List<AccountMonth> findByMonth(@RequestParam("month") String month);
}
