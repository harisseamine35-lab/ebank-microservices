package ma.mundiapolis.ebank.web;

import ma.mundiapolis.ebank.dto.AccountDetails;
import ma.mundiapolis.ebank.entities.Operation;
import ma.mundiapolis.ebank.services.BankAccountService;
import ma.mundiapolis.security.CurrentUser;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

/** Un conseiller voit tous les comptes ; un client voit seulement les siens. */
@RestController
@RequestMapping("/accounts")
@PreAuthorize("hasAnyRole('CLIENT', 'CONSEILLER')")
public class BankAccountRestController {

    public record AmountRequest(BigDecimal amount) {
    }

    public record TransferRequest(String from, String to, BigDecimal amount) {
    }

    private final BankAccountService accountService;

    public BankAccountRestController(BankAccountService accountService) {
        this.accountService = accountService;
    }

    @GetMapping
    public List<AccountDetails> findAll(Authentication authentication) {
        CurrentUser user = CurrentUser.of(authentication);
        return user.conseiller() ? accountService.findAll() : accountService.findByCustomer(user.customerId());
    }

    @GetMapping("/{id}")
    public AccountDetails findById(@PathVariable String id, Authentication authentication) {
        CurrentUser.of(authentication).checkCanRead(accountService.ownerOf(id));
        return accountService.findById(id);
    }

    @GetMapping("/{id}/operations")
    public List<Operation> operations(@PathVariable String id, Authentication authentication) {
        CurrentUser.of(authentication).checkCanRead(accountService.ownerOf(id));
        return accountService.operationsOf(id);
    }

    @GetMapping("/customer/{customerId}")
    public List<AccountDetails> findByCustomer(@PathVariable Long customerId, Authentication authentication) {
        CurrentUser.of(authentication).checkCanRead(customerId);
        return accountService.findByCustomer(customerId);
    }

    @PostMapping("/{id}/credit")
    @PreAuthorize("hasRole('CONSEILLER')")
    public AccountDetails credit(@PathVariable String id, @RequestBody AmountRequest request) {
        return accountService.credit(id, request.amount());
    }

    @PostMapping("/{id}/debit")
    @PreAuthorize("hasRole('CONSEILLER')")
    public AccountDetails debit(@PathVariable String id, @RequestBody AmountRequest request) {
        return accountService.debit(id, request.amount());
    }

    /** Un client peut débiter seulement son propre compte. */
    @PostMapping("/transfer")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void transfer(@RequestBody TransferRequest request, Authentication authentication) {
        CurrentUser.of(authentication).checkCanRead(accountService.ownerOf(String.valueOf(request.from())));
        accountService.transfer(request.from(), request.to(), request.amount());
    }
}
