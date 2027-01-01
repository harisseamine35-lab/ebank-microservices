package ma.mundiapolis.credit.web;

import ma.mundiapolis.credit.entities.LinkCode;
import ma.mundiapolis.credit.services.TelegramLinkService;
import ma.mundiapolis.security.CurrentUser;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;

/** Association du compte Telegram, depuis l'espace client Angular. */
@RestController
@RequestMapping("/credits/telegram")
@PreAuthorize("hasRole('CLIENT')")
public class TelegramRestController {

    public record Code(String code, LocalDateTime expiresAt) {
    }

    public record LinkStatus(boolean linked) {
    }

    private final TelegramLinkService links;

    public TelegramRestController(TelegramLinkService links) {
        this.links = links;
    }

    @GetMapping
    public LinkStatus status(Authentication authentication) {
        return new LinkStatus(links.isLinked(CurrentUser.of(authentication).customerId()));
    }

    @PostMapping("/code")
    public Code createCode(Authentication authentication) {
        CurrentUser user = CurrentUser.of(authentication);
        LinkCode code = links.createCode(user.customerId(), user.name());
        return new Code(code.getCode(), code.getExpiresAt());
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void unlink(Authentication authentication) {
        links.unlink(CurrentUser.of(authentication).customerId());
    }
}
