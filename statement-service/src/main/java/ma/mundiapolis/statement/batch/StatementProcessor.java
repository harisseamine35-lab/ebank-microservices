package ma.mundiapolis.statement.batch;

import ma.mundiapolis.statement.clients.OperationClient.AccountMonth;
import ma.mundiapolis.statement.clients.OperationClient.Operation;
import ma.mundiapolis.statement.entities.Statement;
import ma.mundiapolis.statement.entities.StatementLine;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.item.ItemProcessor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;

/** ItemProcessor : calcule les totaux et prépare le relevé d'un compte. */
@Component
@StepScope
public class StatementProcessor implements ItemProcessor<AccountMonth, Statement> {

    private final String month;

    public StatementProcessor(@Value("#{jobParameters['month']}") String month) {
        this.month = month;
    }

    @Override
    public Statement process(AccountMonth account) {
        BigDecimal debits = total(account, "DEBIT");
        BigDecimal credits = total(account, "CREDIT");
        // Solde d'ouverture = solde juste avant la première opération du mois
        Operation first = account.operations().get(0);
        BigDecimal opening = first.type().equals("CREDIT")
                ? first.balanceAfter().subtract(first.amount())
                : first.balanceAfter().add(first.amount());
        BigDecimal closing = opening.add(credits).subtract(debits);
        // Contrôle : le calcul doit retomber sur le solde enregistré après la dernière opération
        Operation last = account.operations().get(account.operations().size() - 1);
        if (closing.compareTo(last.balanceAfter()) != 0) {
            throw new IllegalStateException("Soldes incohérents pour le compte " + account.accountId());
        }
        return new Statement(account.accountId(), month, account.customerId(), opening, closing, debits, credits,
                account.operations().stream()
                        .map(o -> new StatementLine(o.date(), o.label(), o.type(), o.amount())).toList());
    }

    private BigDecimal total(AccountMonth account, String type) {
        return account.operations().stream().filter(o -> o.type().equals(type))
                .map(Operation::amount).reduce(BigDecimal.ZERO, BigDecimal::add);
    }
}
