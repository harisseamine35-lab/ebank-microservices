package ma.mundiapolis.bot.mcp;

import io.modelcontextprotocol.client.transport.customizer.McpSyncHttpClientRequestCustomizer;
import ma.mundiapolis.security.ServiceToken;
import org.springframework.ai.mcp.McpToolFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class McpConfig {

    /** Ajoute le jeton du chatbot (rôle BOT) à chaque appel MCP. */
    @Bean
    McpSyncHttpClientRequestCustomizer jetonPourMcp(ServiceToken token) {
        return (request, method, uri, body, context) ->
                request.header("Authorization", "Bearer " + token.value());
    }

    /**
     * Le modèle IA ne reçoit pas les outils de credit-service.
     * Seul le code Java les appelle, après la confirmation du client : l'IA ne peut pas déposer une demande seule.
     */
    @Bean
    McpToolFilter outilsVisiblesParLeModele() {
        return (connection, tool) -> !connection.initializeResult().serverInfo().name().equals("credit-service");
    }
}
