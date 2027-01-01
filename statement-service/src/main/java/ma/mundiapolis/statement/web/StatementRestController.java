package ma.mundiapolis.statement.web;

import ma.mundiapolis.security.CurrentUser;
import ma.mundiapolis.statement.batch.StatementJobLauncher;
import ma.mundiapolis.statement.entities.Statement;
import ma.mundiapolis.statement.repositories.StatementRepository;
import org.springframework.batch.core.JobExecutionException;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.YearMonth;
import java.util.List;

/** Un client consulte ses relevés ; un conseiller voit tout et peut lancer le job. */
@RestController
@RequestMapping("/statements")
@PreAuthorize("hasAnyRole('CLIENT', 'CONSEILLER')")
public class StatementRestController {

    private final StatementRepository repository;
    private final StatementJobLauncher launcher;

    public StatementRestController(StatementRepository repository, StatementJobLauncher launcher) {
        this.repository = repository;
        this.launcher = launcher;
    }

    @GetMapping
    public List<Statement> findAll(Authentication authentication) {
        CurrentUser user = CurrentUser.of(authentication);
        return user.conseiller() ? repository.findAllByOrderByMonthDescAccountId()
                : repository.findByCustomerIdOrderByMonthDescAccountId(user.customerId());
    }

    @GetMapping("/{id}")
    public Statement findById(@PathVariable Long id, Authentication authentication) {
        return load(id, authentication);
    }

    @GetMapping("/{id}/pdf")
    public ResponseEntity<byte[]> pdf(@PathVariable Long id, Authentication authentication) {
        Statement statement = load(id, authentication);
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header("Content-Disposition", "attachment; filename=\"releve-" + statement.getAccountId()
                        + "-" + statement.getMonth() + ".pdf\"")
                .body(StatementPdf.create(statement));
    }

    @PostMapping("/jobs")
    @PreAuthorize("hasRole('CONSEILLER')")
    public StatementJobLauncher.Result run(@RequestParam YearMonth month) throws JobExecutionException {
        if (!month.isBefore(YearMonth.now())) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Choisissez un mois terminé");
        }
        StatementJobLauncher.Result result = launcher.run(month);
        if (!result.success()) {
            throw new ResponseStatusException(HttpStatus.BAD_GATEWAY,
                    "Le job a échoué : vérifiez que ebank-service est démarré");
        }
        return result;
    }

    private Statement load(Long id, Authentication authentication) {
        Statement statement = repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Relevé introuvable"));
        CurrentUser.of(authentication).checkCanRead(statement.getCustomerId());
        return statement;
    }
}
