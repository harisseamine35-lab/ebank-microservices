package ma.mundiapolis.statement.batch;

import ma.mundiapolis.statement.entities.Statement;
import ma.mundiapolis.statement.repositories.StatementRepository;
import org.springframework.batch.item.Chunk;
import org.springframework.batch.item.ItemWriter;
import org.springframework.stereotype.Component;

/** ItemWriter : un seul relevé par compte et par mois. S'il existe déjà, il est mis à jour. */
@Component
public class StatementWriter implements ItemWriter<Statement> {

    private final StatementRepository repository;

    public StatementWriter(StatementRepository repository) {
        this.repository = repository;
    }

    @Override
    public void write(Chunk<? extends Statement> chunk) {
        for (Statement statement : chunk) {
            repository.findByAccountIdAndMonth(statement.getAccountId(), statement.getMonth())
                    .ifPresentOrElse(existing -> existing.updateFrom(statement), () -> repository.save(statement));
        }
    }
}
