package ma.mundiapolis.ebank.web;

import ma.mundiapolis.ebank.dto.AccountDetails;
import ma.mundiapolis.ebank.services.BankAccountService;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.util.List;

@RestController
@RequestMapping("/accounts")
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
    public List<AccountDetails> findAll() {
        return accountService.findAll();
    }

    @GetMapping("/{id}")
    public AccountDetails findById(@PathVariable String id) {
        return accountService.findById(id);
    }

    @GetMapping("/customer/{customerId}")
    public List<AccountDetails> findByCustomer(@PathVariable Long customerId) {
        return accountService.findByCustomer(customerId);
    }

    @PostMapping("/{id}/credit")
    public AccountDetails credit(@PathVariable String id, @RequestBody AmountRequest request) {
        return accountService.credit(id, request.amount());
    }

    @PostMapping("/{id}/debit")
    public AccountDetails debit(@PathVariable String id, @RequestBody AmountRequest request) {
        return accountService.debit(id, request.amount());
    }

    @PostMapping("/transfer")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void transfer(@RequestBody TransferRequest request) {
        accountService.transfer(request.from(), request.to(), request.amount());
    }
}
