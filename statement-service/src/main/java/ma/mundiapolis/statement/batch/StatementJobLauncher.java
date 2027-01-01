package ma.mundiapolis.statement.batch;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.batch.core.ExitStatus;
import org.springframework.batch.core.Job;
import org.springframework.batch.core.JobExecution;
import org.springframework.batch.core.JobExecutionException;
import org.springframework.batch.core.JobParametersBuilder;
import org.springframework.batch.core.StepExecution;
import org.springframework.batch.core.launch.JobLauncher;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;

import java.time.YearMonth;

/** Lance le job, à la demande ou chaque mois. */
@Service
public class StatementJobLauncher {

    private static final Logger log = LoggerFactory.getLogger(StatementJobLauncher.class);

    public record Result(String month, boolean success, long statements) {
    }

    private final JobLauncher launcher;
    private final Job job;

    public StatementJobLauncher(JobLauncher launcher, Job job) {
        this.launcher = launcher;
        this.job = job;
    }

    @Scheduled(cron = "${statements.cron}")
    public void previousMonth() throws JobExecutionException {
        log.info("Relevés mensuels : {}", run(YearMonth.now().minusMonths(1)));
    }

    /** synchronized : un seul job à la fois. */
    public synchronized Result run(YearMonth month) throws JobExecutionException {
        // « lancement » change à chaque fois, sinon Spring Batch refuse de relancer un job déjà réussi
        JobExecution execution = launcher.run(job, new JobParametersBuilder()
                .addString("month", month.toString())
                .addLong("lancement", System.currentTimeMillis())
                .toJobParameters());
        long written = execution.getStepExecutions().stream().mapToLong(StepExecution::getWriteCount).sum();
        boolean success = ExitStatus.COMPLETED.getExitCode().equals(execution.getExitStatus().getExitCode());
        return new Result(month.toString(), success, written);
    }
}
