package ma.mundiapolis.ebank.services;

import ma.mundiapolis.ebank.clients.CustomerLookup;
import ma.mundiapolis.ebank.dto.AccountDetails;
import ma.mundiapolis.ebank.dto.AccountMonth;
import ma.mundiapolis.ebank.entities.BankAccount;
import ma.mundiapolis.ebank.entities.Operation;
import ma.mundiapolis.ebank.entities.OperationType;
import ma.mundiapolis.ebank.repositories.BankAccountRepository;
import ma.mundiapolis.ebank.repositories.OperationRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Collectors;

/** Logique partagée par l'API REST et les outils MCP. */
@Service
@Transactional
public class BankAccountService {

    private final BankAccountRepository repository;
    private final OperationRepository operations;
    private final CustomerLookup customers;

    public BankAccountService(BankAccountRepository repository, OperationRepository operations,
                              CustomerLookup customers) {
        this.repository = repository;
        this.operations = operations;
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

    /** Identifiant du client propriétaire : sert à vérifier les droits. */
    public Long ownerOf(String id) {
        return load(id).getCustomerId();
    }

    public List<Operation> operationsOf(String id) {
        return operations.findByAccountIdOrderByIdDesc(load(id).getId());
    }

    public AccountDetails credit(String id, BigDecimal amount) {
        return credit(id, amount, "Dépôt");
    }

    public AccountDetails debit(String id, BigDecimal amount) {
        return debit(id, amount, "Retrait");
    }

    /** Les deux opérations réussissent ensemble ou sont annulées ensemble. */
    public void transfer(String from, String to, BigDecimal amount) {
        if (from == null || to == null || from.equals(to)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Indiquez deux comptes différents");
        }
        debit(from, amount, "Virement vers " + to);
        credit(to, amount, "Virement de " + from);
    }

    /** Comptes qui ont au moins une opération pendant le mois, avec ces opérations (pour les relevés). */
    public List<AccountMonth> accountsWithOperations(YearMonth month) {
        Map<String, List<Operation>> byAccount = operations
                .findByDateGreaterThanEqualAndDateLessThanOrderById(
                        month.atDay(1).atStartOfDay(), month.plusMonths(1).atDay(1).atStartOfDay())
                .stream()
                .collect(Collectors.groupingBy(Operation::getAccountId, TreeMap::new, Collectors.toList()));
        return byAccount.entrySet().stream()
                .map(e -> new AccountMonth(e.getKey(), ownerOf(e.getKey()), e.getValue()))
                .toList();
    }

    private AccountDetails credit(String id, BigDecimal amount, String label) {
        checkAmount(amount);
        BankAccount account = load(id);
        account.setBalance(account.getBalance().add(amount));
        record(account, OperationType.CREDIT, amount, label);
        return toDetails(account);
    }

    private AccountDetails debit(String id, BigDecimal amount, String label) {
        checkAmount(amount);
        BankAccount account = load(id);
        if (account.getBalance().compareTo(amount) < 0) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Solde insuffisant sur le compte " + id);
        }
        account.setBalance(account.getBalance().subtract(amount));
        record(account, OperationType.DEBIT, amount, label);
        return toDetails(account);
    }

    /** L'historique est écrit dans la même transaction que le solde. */
    private void record(BankAccount account, OperationType type, BigDecimal amount, String label) {
        operations.save(new Operation(account.getId(), type, amount, account.getBalance(), label,
                LocalDateTime.now()));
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
