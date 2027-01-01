package ma.mundiapolis.credit.repositories;

import ma.mundiapolis.credit.entities.CreditRequest;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

public interface CreditRequestRepository extends JpaRepository<CreditRequest, Long> {
    List<CreditRequest> findByCustomerIdOrderByIdDesc(Long customerId);

    List<CreditRequest> findAllByOrderByIdDesc();

    List<CreditRequest> findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(LocalDateTime start, LocalDateTime end);

    Optional<CreditRequest> findByRequestKey(String requestKey);
}
