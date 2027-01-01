package ma.mundiapolis.bot.credit;

import ma.mundiapolis.bot.mcp.McpGateway;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/** Les quatre outils MCP de credit-service, vus comme de simples méthodes Java. */
@Component
public class CreditTools {

    public record Link(boolean success, String message, Long customerId, String customerName) {
    }

    public record Submission(boolean success, String message, String reference) {
    }

    public record Credit(String reference, BigDecimal amount, int durationMonths, String status, String reason,
                         String createdAt) {
    }

    public record Credits(boolean success, String message, List<Credit> requests) {
    }

    private static final String SERVER = "credit-service";

    private final McpGateway mcp;

    public CreditTools(McpGateway mcp) {
        this.mcp = mcp;
    }

    public Link link(String code, long telegramId) {
        return mcp.call(SERVER, "linkTelegramAccount", Map.of("code", code, "telegramId", telegramId), Link.class);
    }

    public Link customerOf(long telegramId) {
        return mcp.call(SERVER, "getTelegramCustomer", Map.of("telegramId", telegramId), Link.class);
    }

    public Submission submit(long telegramId, BigDecimal amount, int months, String requestKey) {
        return mcp.call(SERVER, "submitCreditRequest", Map.of("telegramId", telegramId, "amount", amount,
                "durationMonths", months, "requestKey", requestKey), Submission.class);
    }

    public Credits list(long telegramId) {
        return mcp.call(SERVER, "listMyCreditRequests", Map.of("telegramId", telegramId), Credits.class);
    }
}
