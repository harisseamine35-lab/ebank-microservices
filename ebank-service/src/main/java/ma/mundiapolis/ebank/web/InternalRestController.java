package ma.mundiapolis.ebank.web;

import ma.mundiapolis.ebank.dto.AccountMonth;
import ma.mundiapolis.ebank.services.BankAccountService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.YearMonth;
import java.util.List;

/** Réservé aux autres micro-services (rôle SERVICE). La gateway ne publie pas cette adresse. */
@RestController
public class InternalRestController {

    private final BankAccountService accountService;

    public InternalRestController(BankAccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping("/internal/operations")
    public List<AccountMonth> operationsOfMonth(@RequestParam YearMonth month) {
        return accountService.accountsWithOperations(month);
    }
}
