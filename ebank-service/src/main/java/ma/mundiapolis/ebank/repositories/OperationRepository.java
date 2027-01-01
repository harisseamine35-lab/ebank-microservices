package ma.mundiapolis.ebank.repositories;

import ma.mundiapolis.ebank.entities.Operation;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;

public interface OperationRepository extends JpaRepository<Operation, Long> {
    List<Operation> findByAccountIdOrderByIdDesc(String accountId);

    List<Operation> findTop100ByPublishedFalseOrderById();

    List<Operation> findByDateGreaterThanEqualAndDateLessThanOrderById(LocalDateTime start, LocalDateTime end);
}
