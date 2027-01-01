package ma.mundiapolis.bot.mcp;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.modelcontextprotocol.client.McpSyncClient;
import io.modelcontextprotocol.spec.McpSchema;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/** Appelle un outil MCP directement depuis Java, sans passer par le modèle IA. */
@Component
public class McpGateway {

    private static final Logger log = LoggerFactory.getLogger(McpGateway.class);

    private final List<McpSyncClient> clients;
    private final ObjectMapper json;

    public McpGateway(List<McpSyncClient> clients, ObjectMapper json) {
        this.clients = clients;
        this.json = json;
    }

    /** Renvoie la réponse de l'outil, en JSON. */
    public String call(String server, String tool, Map<String, Object> arguments) {
        McpSyncClient client = clients.stream()
                .filter(c -> c.getServerInfo() != null && server.equals(c.getServerInfo().name()))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(server + " n'est pas connecté"));
        reconnect(client);
        McpSchema.CallToolResult result = client.callTool(new McpSchema.CallToolRequest(tool, arguments));
        String text = result.content().stream()
                .filter(McpSchema.TextContent.class::isInstance)
                .map(c -> ((McpSchema.TextContent) c).text())
                .findFirst().orElse("");
        if (Boolean.TRUE.equals(result.isError())) {
            throw new IllegalStateException("L'outil " + tool + " a échoué : " + text);
        }
        return text;
    }

    /** À appeler avant de donner les outils au modèle IA. */
    public void reconnectAll() {
        clients.forEach(McpGateway::reconnect);
    }

    /**
     * Si un micro-service a redémarré, l'ancienne session MCP n'existe plus.
     * Le ping échoue une fois, puis le client MCP ouvre une nouvelle session à l'appel suivant.
     */
    private static void reconnect(McpSyncClient client) {
        try {
            client.ping();
        } catch (RuntimeException e) {
            log.info("Nouvelle session MCP nécessaire ({})", e.getClass().getSimpleName());
        }
    }

    public <T> T call(String server, String tool, Map<String, Object> arguments, Class<T> type) {
        try {
            return json.readValue(call(server, tool, arguments), type);
        } catch (JsonProcessingException e) {
            throw new IllegalStateException("Réponse illisible de l'outil " + tool, e);
        }
    }
}
