package ma.mundiapolis.customer.web;

import ma.mundiapolis.customer.entities.Customer;
import ma.mundiapolis.customer.services.CustomerService;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/** La liste des clients est réservée au conseiller. */
@RestController
@RequestMapping("/customers")
@PreAuthorize("hasRole('CONSEILLER')")
public class CustomerRestController {

    private final CustomerService customerService;

    public CustomerRestController(CustomerService customerService) {
        this.customerService = customerService;
    }

    @GetMapping
    public List<Customer> findAll() {
        return customerService.findAll();
    }

    /** SERVICE : ebank-service a besoin du nom du client. */
    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('CONSEILLER', 'SERVICE')")
    public Customer findById(@PathVariable Long id) {
        return customerService.findById(id);
    }

    @GetMapping("/search")
    public List<Customer> search(@RequestParam String keyword) {
        return customerService.search(keyword);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Customer create(@RequestBody Customer customer) {
        return customerService.create(customer.getName(), customer.getEmail());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        customerService.delete(id);
    }
}
