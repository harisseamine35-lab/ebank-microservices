package ma.mundiapolis.ebank;

import ma.mundiapolis.ebank.entities.AccountType;
import ma.mundiapolis.ebank.entities.BankAccount;
import ma.mundiapolis.ebank.repositories.BankAccountRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.context.annotation.Bean;

import java.math.BigDecimal;
import java.util.List;

@SpringBootApplication
@EnableFeignClients
public class EbankServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(EbankServiceApplication.class, args);
    }

    @Bean
    CommandLineRunner donneesInitiales(BankAccountRepository repository) {
        return args -> repository.saveAll(List.of(
                new BankAccount("CC-1", AccountType.COURANT, new BigDecimal("12000.00"), 1L),
                new BankAccount("CE-1", AccountType.EPARGNE, new BigDecimal("45000.00"), 1L),
                new BankAccount("CC-2", AccountType.COURANT, new BigDecimal("8500.00"), 2L),
                new BankAccount("CC-3", AccountType.COURANT, new BigDecimal("3200.00"), 3L)));
    }
}
