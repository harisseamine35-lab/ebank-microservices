package ma.mundiapolis.customer;

import ma.mundiapolis.customer.entities.Customer;
import ma.mundiapolis.customer.repositories.CustomerRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;

import java.util.List;

@SpringBootApplication
public class CustomerServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(CustomerServiceApplication.class, args);
    }

    @Bean
    CommandLineRunner donneesInitiales(CustomerRepository repository) {
        return args -> {
            if (repository.count() > 0) return;
            repository.saveAll(List.of(
                    new Customer(null, "Hassan Alami", "hassan@example.com"),
                    new Customer(null, "Imane Bennani", "imane@example.com"),
                    new Customer(null, "Mohamed Idrissi", "mohamed@example.com")));
        };
    }
}
