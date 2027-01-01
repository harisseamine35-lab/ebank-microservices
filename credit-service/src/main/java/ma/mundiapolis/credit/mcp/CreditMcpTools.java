package ma.mundiapolis.credit.mcp;

import ma.mundiapolis.credit.entities.Channel;
import ma.mundiapolis.credit.entities.CreditRequest;
import ma.mundiapolis.credit.entities.CreditStatus;
import ma.mundiapolis.credit.entities.TelegramLink;
import ma.mundiapolis.credit.services.CreditService;
import ma.mundiapolis.credit.services.TelegramLinkService;
import org.springaicommunity.mcp.annotation.McpTool;
import org.springaicommunity.mcp.annotation.McpToolParam;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ResponseStatusException;

import java.math.BigDecimal;
import java.util.List;
import java.util.function.Supplier;

/**
 * Outils MCP du chatbot Telegram. Ils reçoivent l'identifiant Telegram, jamais l'identifiant du client :
 * c'est ce service qui retrouve le client grâce à l'association vérifiée.
 */
@Component
public class CreditMcpTools {

    /** En cas de refus, success vaut false et message explique pourquoi. */
    public record LinkResult(boolean success, String message, Long customerId, String customerName) {
    }

    public record SubmitResult(boolean success, String message, String reference) {
    }

    public record CreditSummary(String reference, BigDecimal amount, int durationMonths, CreditStatus status,
                                String reason, String createdAt) {
    }

    public record ListResult(boolean success, String message, List<CreditSummary> requests) {
    }

    private final CreditService creditService;
    private final TelegramLinkService links;

    public CreditMcpTools(CreditService creditService, TelegramLinkService links) {
        this.creditService = creditService;
        this.links = links;
    }

    @McpTool(name = "linkTelegramAccount", description = "Associe un compte Telegram à un client grâce à son code")
    public LinkResult linkTelegramAccount(
            @McpToolParam(description = "Code créé dans l'espace client Angular") String code,
            @McpToolParam(description = "Identifiant Telegram") Long telegramId) {
        return link(() -> links.link(code, telegramId));
    }

    @McpTool(name = "getTelegramCustomer", description = "Donne le client associé à un compte Telegram")
    public LinkResult getTelegramCustomer(
            @McpToolParam(description = "Identifiant Telegram") Long telegramId) {
        return link(() -> links.customerOf(telegramId));
    }

    @McpTool(name = "submitCreditRequest",
            description = "Dépose une demande de crédit déjà confirmée par le client et renvoie sa référence")
    public SubmitResult submitCreditRequest(
            @McpToolParam(description = "Identifiant Telegram") Long telegramId,
            @McpToolParam(description = "Montant en MAD") BigDecimal amount,
            @McpToolParam(description = "Durée en mois") Integer durationMonths,
            @McpToolParam(description = "Clé unique de la confirmation") String requestKey) {
        try {
            TelegramLink customer = links.customerOf(telegramId);
            CreditRequest request = creditService.submit(customer.getCustomerId(), customer.getCustomerName(),
                    amount, durationMonths, Channel.TELEGRAM, requestKey);
            return new SubmitResult(true, "Demande enregistrée", request.getReference());
        } catch (ResponseStatusException e) {
            return new SubmitResult(false, e.getReason(), null);
        }
    }

    /** Extension choisie : suivi des demandes via Telegram. */
    @McpTool(name = "listMyCreditRequests", description = "Liste les demandes de crédit du client associé à ce compte Telegram")
    public ListResult listMyCreditRequests(
            @McpToolParam(description = "Identifiant Telegram") Long telegramId) {
        try {
            TelegramLink customer = links.customerOf(telegramId);
            return new ListResult(true, null, creditService.findByCustomer(customer.getCustomerId()).stream()
                    .map(r -> new CreditSummary(r.getReference(), r.getAmount(), r.getDurationMonths(), r.getStatus(),
                            r.getReason(), r.getCreatedAt().toLocalDate().toString()))
                    .toList());
        } catch (ResponseStatusException e) {
            return new ListResult(false, e.getReason(), List.of());
        }
    }

    private LinkResult link(Supplier<TelegramLink> action) {
        try {
            TelegramLink link = action.get();
            return new LinkResult(true, null, link.getCustomerId(), link.getCustomerName());
        } catch (ResponseStatusException e) {
            return new LinkResult(false, e.getReason(), null, null);
        }
    }
}
