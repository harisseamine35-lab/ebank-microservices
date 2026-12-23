package ma.mundiapolis.ebank.clients;

import ma.mundiapolis.ebank.dto.Customer;
import org.springframework.cloud.openfeign.FeignClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

/** Feign trouve l'adresse de customer-service dans Eureka grâce à son nom. */
@FeignClient(name = "customer-service")
public interface CustomerRestClient {

    @GetMapping("/customers/{id}")
    Customer findById(@PathVariable("id") Long id);
}
