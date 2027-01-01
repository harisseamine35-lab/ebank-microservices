package ma.mundiapolis.credit.repositories;

import ma.mundiapolis.credit.entities.TelegramLink;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TelegramLinkRepository extends JpaRepository<TelegramLink, Long> {
    boolean existsByCustomerId(Long customerId);

    void deleteByCustomerId(Long customerId);
}
