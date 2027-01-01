package ma.mundiapolis.bot.agent;

import ma.mundiapolis.bot.mcp.McpGateway;
import org.springframework.ai.tool.annotation.Tool;

import java.util.Map;

/**
 * Outil donné au modèle IA quand il parle à un client.
 * Il n'a aucun paramètre : même si le client demande le compte d'un autre, le modèle ne peut pas changer d'identité.
 */
public class CustomerTools {

    private final McpGateway mcp;
    private final Long customerId;

    public CustomerTools(McpGateway mcp, Long customerId) {
        this.mcp = mcp;
        this.customerId = customerId;
    }

    @Tool(name = "mesComptes", description = "Donne les comptes et les soldes du client connecté")
    public String mesComptes() {
        return mcp.call("ebank-service", "getAccountsByCustomer", Map.of("customerId", customerId));
    }
}
