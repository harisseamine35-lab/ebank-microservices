package ma.mundiapolis.customer.services;

import ma.mundiapolis.customer.entities.Customer;
import ma.mundiapolis.customer.repositories.CustomerRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

/** Logique partagée par l'API REST et les outils MCP. */
@Service
public class CustomerService {

    private final CustomerRepository repository;

    public CustomerService(CustomerRepository repository) {
        this.repository = repository;
    }

    public List<Customer> findAll() {
        return repository.findAll();
    }

    public Customer findById(Long id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Client introuvable : " + id));
    }

    public List<Customer> search(String keyword) {
        return repository.findByNameContainingIgnoreCase(keyword);
    }

    public Customer create(String name, String email) {
        if (name == null || name.isBlank() || email == null || !email.contains("@")) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Nom ou email invalide");
        }
        return repository.save(new Customer(null, name, email));
    }

    public void delete(Long id) {
        repository.delete(findById(id));
    }
}
