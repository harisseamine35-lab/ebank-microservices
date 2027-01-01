package ma.mundiapolis.credit.services;

import ma.mundiapolis.credit.entities.LinkCode;
import ma.mundiapolis.credit.entities.TelegramLink;
import ma.mundiapolis.credit.repositories.LinkCodeRepository;
import ma.mundiapolis.credit.repositories.TelegramLinkRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.security.SecureRandom;
import java.time.LocalDateTime;

/**
 * Associe un compte Telegram à un client.
 * Le code est créé dans une session Angular authentifiée : le client qui l'envoie au bot prouve son identité.
 */
@Service
@Transactional
public class TelegramLinkService {

    // Sans 0/O ni 1/I, faciles à confondre
    private static final String LETTERS = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
    private static final int CODE_LENGTH = 8;
    private static final int CODE_MINUTES = 10;

    private final LinkCodeRepository codes;
    private final TelegramLinkRepository links;
    private final SecureRandom random = new SecureRandom();

    public TelegramLinkService(LinkCodeRepository codes, TelegramLinkRepository links) {
        this.codes = codes;
        this.links = links;
    }

    public LinkCode createCode(Long customerId, String customerName) {
        if (customerId == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Ce compte n'est associé à aucun client");
        }
        codes.deleteByCustomerId(customerId);
        StringBuilder code = new StringBuilder();
        for (int i = 0; i < CODE_LENGTH; i++) code.append(LETTERS.charAt(random.nextInt(LETTERS.length())));
        return codes.save(new LinkCode(code.toString(), customerId, customerName,
                LocalDateTime.now().plusMinutes(CODE_MINUTES)));
    }

    public TelegramLink link(String code, Long telegramId) {
        LinkCode found = codes.findById(code == null ? "" : code.strip().toUpperCase())
                .filter(c -> c.getExpiresAt().isAfter(LocalDateTime.now()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.BAD_REQUEST,
                        "Code invalide ou expiré. Créez un nouveau code dans votre espace E-Bank."));
        codes.delete(found);
        // Un client a un seul compte Telegram associé
        links.deleteByCustomerId(found.getCustomerId());
        links.flush();
        return links.save(new TelegramLink(telegramId, found.getCustomerId(), found.getCustomerName()));
    }

    @Transactional(readOnly = true)
    public TelegramLink customerOf(Long telegramId) {
        return links.findById(telegramId).orElseThrow(() -> new ResponseStatusException(HttpStatus.FORBIDDEN,
                "Votre compte Telegram n'est pas encore associé à E-Bank."));
    }

    @Transactional(readOnly = true)
    public boolean isLinked(Long customerId) {
        return links.existsByCustomerId(customerId);
    }

    public void unlink(Long customerId) {
        links.deleteByCustomerId(customerId);
    }
}
