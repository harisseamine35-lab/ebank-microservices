package ma.mundiapolis.statement.repositories;

import ma.mundiapolis.statement.entities.Statement;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface StatementRepository extends JpaRepository<Statement, Long> {
    List<Statement> findByCustomerIdOrderByMonthDescAccountId(Long customerId);

    List<Statement> findAllByOrderByMonthDescAccountId();

    Optional<Statement> findByAccountIdAndMonth(String accountId, String month);
}
