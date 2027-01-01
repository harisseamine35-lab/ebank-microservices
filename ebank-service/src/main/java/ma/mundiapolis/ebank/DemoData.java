package ma.mundiapolis.ebank;

import ma.mundiapolis.ebank.entities.AccountType;
import ma.mundiapolis.ebank.entities.BankAccount;
import ma.mundiapolis.ebank.entities.Operation;
import ma.mundiapolis.ebank.entities.OperationType;
import ma.mundiapolis.ebank.repositories.BankAccountRepository;
import ma.mundiapolis.ebank.repositories.OperationRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

/** Données fictives : quatre comptes et leurs opérations des deux mois précédents. */
@Component
public class DemoData implements CommandLineRunner {

    /** mois = nombre de mois avant le mois actuel ; un montant négatif est un débit. */
    private record Line(int mois, int jour, String montant, String libelle) {
    }

    private final BankAccountRepository accounts;
    private final OperationRepository operations;

    public DemoData(BankAccountRepository accounts, OperationRepository operations) {
        this.accounts = accounts;
        this.operations = operations;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (accounts.count() > 0) return;
        create("CC-1", AccountType.COURANT, "12000.00", 1L, List.of(
                new Line(2, 1, "9000.00", "Salaire"), new Line(2, 5, "-3500.00", "Loyer"),
                new Line(2, 18, "-820.50", "Courses"), new Line(1, 1, "9000.00", "Salaire"),
                new Line(1, 5, "-3500.00", "Loyer"), new Line(1, 12, "-640.25", "Courses"),
                new Line(1, 20, "-1000.00", "Virement vers CE-1")));
        create("CE-1", AccountType.EPARGNE, "45000.00", 1L, List.of(
                new Line(1, 20, "1000.00", "Virement de CC-1")));
        create("CC-2", AccountType.COURANT, "8500.00", 2L, List.of(
                new Line(2, 3, "7500.00", "Salaire"), new Line(1, 3, "7500.00", "Salaire"),
                new Line(1, 9, "-2150.75", "Ordinateur")));
        // CC-3 n'a aucune opération : aucun relevé ne doit être créé pour lui
        create("CC-3", AccountType.COURANT, "3200.00", 3L, List.of());
    }

    /** Le solde de départ est calculé pour arriver exactement au solde actuel. */
    private void create(String id, AccountType type, String balance, Long customerId, List<Line> lines) {
        BigDecimal current = new BigDecimal(balance);
        accounts.save(new BankAccount(id, type, current, customerId, LocalDate.now().minusYears(1)));
        BigDecimal running = current;
        for (Line line : lines) running = running.subtract(new BigDecimal(line.montant()));
        List<Operation> result = new ArrayList<>();
        LocalDate month = LocalDate.now().withDayOfMonth(1);
        for (Line line : lines) {
            BigDecimal amount = new BigDecimal(line.montant());
            running = running.add(amount);
            result.add(new Operation(id, amount.signum() > 0 ? OperationType.CREDIT : OperationType.DEBIT,
                    amount.abs(), running, line.libelle(),
                    month.minusMonths(line.mois()).withDayOfMonth(line.jour()).atTime(10, 0)));
        }
        operations.saveAll(result);
    }
}
