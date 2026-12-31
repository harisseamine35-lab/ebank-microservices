package ma.mundiapolis.ebank.services;

import ma.mundiapolis.ebank.clients.CustomerLookup;
import ma.mundiapolis.ebank.dto.AccountDetails;
import ma.mundiapolis.ebank.entities.BankAccount;
import ma.mundiapolis.ebank.repositories.BankAccountRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;

/** Logique partagée par l'API REST et les outils MCP. */
@Service
@Transactional
public class BankAccountService {

    private final BankAccountRepository repository;
    private final CustomerLookup customers;

    public BankAccountService(BankAccountRepository repository, CustomerLookup customers) {
        this.repository = repository;
        this.customers = customers;
    }

    public List<AccountDetails> findAll() {
        return repository.findAll().stream().map(this::toDetails).toList();
    }

    public AccountDetails findById(String id) {
        return toDetails(load(id));
    }

    public List<AccountDetails> findByCustomer(Long customerId) {
        return repository.findByCustomerId(customerId).stream().map(this::toDetails).toList();
    }

    public AccountDetails credit(String id, BigDecimal amount) {
        checkAmount(amount);
        BankAccount account = load(id);
        account.setBalance(account.getBalance().add(amount));
        return toDetails(account);
    }

    public AccountDetails debit(String id, BigDecimal amount) {
        checkAmount(amount);
        BankAccount account = load(id);
        if (account.getBalance().compareTo(amount) < 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Solde insuffisant sur le compte " + id);
        }
        account.setBalance(account.getBalance().subtract(amount));
        return toDetails(account);
    }

    /** Les deux opérations réussissent ensemble ou sont annulées ensemble. */
    public void transfer(String from, String to, BigDecimal amount) {
        if (from.equals(to)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Les deux comptes sont identiques");
        }
        debit(from, amount);
        credit(to, amount);
    }

    private BankAccount load(String id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Compte introuvable : " + id));
    }

    private void checkAmount(BigDecimal amount) {
        if (amount == null || amount.signum() <= 0 || amount.stripTrailingZeros().scale() > 2) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Montant invalide");
        }
    }

    private AccountDetails toDetails(BankAccount a) {
        return new AccountDetails(a.getId(), a.getType(), a.getBalance(), "MAD", a.getCreatedAt(),
                customers.findById(a.getCustomerId()));
    }
}
