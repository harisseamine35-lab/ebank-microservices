package ma.mundiapolis.bot.agent;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import ma.mundiapolis.bot.mcp.McpGateway;
import org.springframework.ai.tool.annotation.Tool;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

/**
 * Outil donné au modèle IA quand il parle à un client.
 * Il n'a aucun paramètre : même si le client demande le compte d'un autre, le modèle ne peut pas changer d'identité.
 */
public class CustomerTools {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Account(String id, String type, BigDecimal balance, String currency) {
    }

    public record MyAccounts(List<Account> comptes, BigDecimal soldeTotal) {
    }

    private final McpGateway mcp;
    private final Long customerId;

    public CustomerTools(McpGateway mcp, Long customerId) {
        this.mcp = mcp;
        this.customerId = customerId;
    }

    /** Le total est calculé ici : un modèle IA peut se tromper dans une addition. */
    @Tool(name = "mesComptes", description = "Donne les comptes du client connecté, leurs soldes et le solde total")
    public MyAccounts mesComptes() {
        List<Account> accounts = List.of(mcp.call("ebank-service", "getAccountsByCustomer",
                Map.of("customerId", customerId), Account[].class));
        BigDecimal total = accounts.stream().map(Account::balance).reduce(BigDecimal.ZERO, BigDecimal::add);
        return new MyAccounts(accounts, total);
    }
}
