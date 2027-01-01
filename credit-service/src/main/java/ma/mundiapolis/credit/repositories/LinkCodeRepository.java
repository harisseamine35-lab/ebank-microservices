package ma.mundiapolis.credit.repositories;

import ma.mundiapolis.credit.entities.LinkCode;
import org.springframework.data.jpa.repository.JpaRepository;

public interface LinkCodeRepository extends JpaRepository<LinkCode, String> {
    void deleteByCustomerId(Long customerId);
}
