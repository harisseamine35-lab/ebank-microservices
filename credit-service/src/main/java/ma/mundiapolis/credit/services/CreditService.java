package ma.mundiapolis.credit.services;

import ma.mundiapolis.credit.entities.Channel;
import ma.mundiapolis.credit.entities.CreditRequest;
import ma.mundiapolis.credit.entities.CreditStatus;
import ma.mundiapolis.credit.repositories.CreditRequestRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

/** Règles communes aux deux canaux : Angular (API REST) et Telegram (outils MCP). */
@Service
@Transactional
public class CreditService {

    static final BigDecimal MIN_AMOUNT = new BigDecimal("1000");
    static final BigDecimal MAX_AMOUNT = new BigDecimal("500000");
    static final int MIN_MONTHS = 6;
    static final int MAX_MONTHS = 84;

    /** averageMinutes est null tant qu'aucune demande n'a été traitée. */
    public record Stats(long total, long pending, long accepted, long refused, Double averageMinutes,
                        long fromAngular, long fromTelegram) {
    }

    private final CreditRequestRepository repository;

    public CreditService(CreditRequestRepository repository) {
        this.repository = repository;
    }

    public CreditRequest submit(Long customerId, String customerName, BigDecimal amount, Integer months,
                                Channel channel, String requestKey) {
        if (customerId == null) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Ce compte n'est associé à aucun client");
        }
        if (requestKey != null) {
            var existing = repository.findByRequestKey(requestKey);
            if (existing.isPresent()) return existing.get();
        }
        if (amount == null || amount.compareTo(MIN_AMOUNT) < 0 || amount.compareTo(MAX_AMOUNT) > 0
                || amount.stripTrailingZeros().scale() > 2) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Le montant doit être compris entre " + MIN_AMOUNT + " et " + MAX_AMOUNT + " MAD");
        }
        if (months == null || months < MIN_MONTHS || months > MAX_MONTHS) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "La durée doit être comprise entre " + MIN_MONTHS + " et " + MAX_MONTHS + " mois");
        }
        String reference = "CR-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        return repository.saveAndFlush(
                new CreditRequest(reference, customerId, customerName, amount, months, channel, requestKey));
    }

    @Transactional(readOnly = true)
    public List<CreditRequest> findByCustomer(Long customerId) {
        return repository.findByCustomerIdOrderByIdDesc(customerId);
    }

    @Transactional(readOnly = true)
    public List<CreditRequest> findAll() {
        return repository.findAllByOrderByIdDesc();
    }

    @Transactional(readOnly = true)
    public CreditRequest findById(Long id) {
        return repository.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Demande introuvable"));
    }

    /** Une demande traitée garde sa décision : un second traitement est refusé. */
    public CreditRequest decide(Long id, boolean accepted, String reason, String adviser) {
        if (reason == null || reason.isBlank() || reason.strip().length() > 500) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le motif est obligatoire (500 caractères maximum)");
        }
        CreditRequest request = findById(id);
        if (request.getStatus() != CreditStatus.EN_ATTENTE) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, "Cette demande a déjà été traitée");
        }
        request.decide(accepted ? CreditStatus.ACCEPTEE : CreditStatus.REFUSEE, reason.strip(), adviser);
        return repository.saveAndFlush(request);
    }

    /** Statistiques des demandes déposées entre deux dates incluses. Une date absente ne filtre pas. */
    @Transactional(readOnly = true)
    public Stats stats(LocalDate from, LocalDate to) {
        LocalDateTime start = from == null ? LocalDate.of(2000, 1, 1).atStartOfDay() : from.atStartOfDay();
        LocalDateTime end = to == null ? LocalDate.of(3000, 1, 1).atStartOfDay() : to.plusDays(1).atStartOfDay();
        List<CreditRequest> requests = repository.findByCreatedAtGreaterThanEqualAndCreatedAtLessThan(start, end);
        var average = requests.stream().filter(r -> r.getDecidedAt() != null)
                .mapToLong(r -> Duration.between(r.getCreatedAt(), r.getDecidedAt()).toMillis()).average();
        return new Stats(requests.size(),
                count(requests, CreditStatus.EN_ATTENTE), count(requests, CreditStatus.ACCEPTEE),
                count(requests, CreditStatus.REFUSEE),
                average.isPresent() ? average.getAsDouble() / 60000 : null,
                requests.stream().filter(r -> r.getChannel() == Channel.ANGULAR).count(),
                requests.stream().filter(r -> r.getChannel() == Channel.TELEGRAM).count());
    }

    private long count(List<CreditRequest> requests, CreditStatus status) {
        return requests.stream().filter(r -> r.getStatus() == status).count();
    }
}
