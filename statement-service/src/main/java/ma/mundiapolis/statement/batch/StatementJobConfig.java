package ma.mundiapolis.statement.batch;

import ma.mundiapolis.statement.clients.OperationClient;
import ma.mundiapolis.statement.clients.OperationClient.AccountMonth;
import ma.mundiapolis.statement.entities.Statement;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.Step;
import org.springframework.batch.core.configuration.annotation.StepScope;
import org.springframework.batch.core.job.builder.JobBuilder;
import org.springframework.batch.core.repository.JobRepository;
import org.springframework.batch.core.step.builder.StepBuilder;
import org.springframework.batch.item.support.ListItemReader;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.transaction.PlatformTransactionManager;

/** Job « relevés » : lire les comptes du mois, calculer un relevé par compte, enregistrer. */
@Configuration
public class StatementJobConfig {

    /** ItemReader : comptes concernés et leurs opérations, pour le mois passé en paramètre. */
    @Bean
    @StepScope
    ListItemReader<AccountMonth> reader(OperationClient client, @Value("#{jobParameters['month']}") String month) {
        return new ListItemReader<>(client.findByMonth(month));
    }

    /** Une étape, par lots de 10 comptes : chaque lot est une transaction. */
    @Bean
    Step statementStep(JobRepository jobRepository, PlatformTransactionManager transactions,
                       ListItemReader<AccountMonth> reader, StatementProcessor processor, StatementWriter writer) {
        return new StepBuilder("statementStep", jobRepository)
                .<AccountMonth, Statement>chunk(10, transactions)
                .reader(reader)
                .processor(processor)
                .writer(writer)
                .build();
    }

    @Bean
    Job statementJob(JobRepository jobRepository, Step statementStep) {
        return new JobBuilder("statementJob", jobRepository).start(statementStep).build();
    }
}
