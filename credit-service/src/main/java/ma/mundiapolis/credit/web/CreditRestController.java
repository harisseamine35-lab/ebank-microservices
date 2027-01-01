package ma.mundiapolis.credit.web;

import ma.mundiapolis.credit.entities.Channel;
import ma.mundiapolis.credit.entities.CreditRequest;
import ma.mundiapolis.credit.services.CreditService;
import ma.mundiapolis.security.CurrentUser;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/credits")
public class CreditRestController {

    /** Le client n'est pas dans le corps : son identité vient toujours du jeton. */
    public record NewCredit(BigDecimal amount, Integer durationMonths) {
    }

    public record Decision(boolean accepted, String reason) {
    }

    private final CreditService creditService;

    public CreditRestController(CreditService creditService) {
        this.creditService = creditService;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('CLIENT')")
    public CreditRequest submit(@RequestBody NewCredit credit, Authentication authentication) {
        CurrentUser user = CurrentUser.of(authentication);
        return creditService.submit(user.customerId(), user.name(), credit.amount(), credit.durationMonths(),
                Channel.ANGULAR, null);
    }

    @GetMapping("/mine")
    @PreAuthorize("hasRole('CLIENT')")
    public List<CreditRequest> mine(Authentication authentication) {
        return creditService.findByCustomer(CurrentUser.of(authentication).customerId());
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('CLIENT', 'CONSEILLER')")
    public CreditRequest findById(@PathVariable Long id, Authentication authentication) {
        CreditRequest request = creditService.findById(id);
        CurrentUser.of(authentication).checkCanRead(request.getCustomerId());
        return request;
    }

    @GetMapping
    @PreAuthorize("hasRole('CONSEILLER')")
    public List<CreditRequest> findAll() {
        return creditService.findAll();
    }

    @PutMapping("/{id}/decision")
    @PreAuthorize("hasRole('CONSEILLER')")
    public CreditRequest decide(@PathVariable Long id, @RequestBody Decision decision, Authentication authentication) {
        return creditService.decide(id, decision.accepted(), decision.reason(), authentication.getName());
    }

    @GetMapping("/stats")
    @PreAuthorize("hasRole('CONSEILLER')")
    public CreditService.Stats stats(@RequestParam(required = false) LocalDate from,
                                     @RequestParam(required = false) LocalDate to) {
        return creditService.stats(from, to);
    }
}
