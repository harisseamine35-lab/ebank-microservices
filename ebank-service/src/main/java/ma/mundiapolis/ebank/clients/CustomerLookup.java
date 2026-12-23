package ma.mundiapolis.ebank.clients;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import ma.mundiapolis.ebank.dto.Customer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

/** Appel protégé : si customer-service est en panne, les comptes restent consultables. */
@Component
public class CustomerLookup {

    private static final Logger log = LoggerFactory.getLogger(CustomerLookup.class);

    private final CustomerRestClient client;

    public CustomerLookup(CustomerRestClient client) {
        this.client = client;
    }

    @CircuitBreaker(name = "customerService", fallbackMethod = "customerParDefaut")
    public Customer findById(Long id) {
        return client.findById(id);
    }

    public Customer customerParDefaut(Long id, Throwable cause) {
        log.warn("customer-service indisponible pour le client {} : {}", id, cause.toString());
        return new Customer(id, "Non disponible", "Non disponible");
    }
}
