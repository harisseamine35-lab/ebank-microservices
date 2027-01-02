package ma.mundiapolis.bot;

import com.fasterxml.jackson.databind.ObjectMapper;
import ma.mundiapolis.bot.agent.CustomerTools;
import ma.mundiapolis.bot.mcp.McpGateway;
import org.junit.jupiter.api.Test;
import org.springframework.ai.support.ToolCallbacks;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

/** Le total des soldes est calculé par le code Java, pas par le modèle IA. */
class CustomerToolsTest {

    @Test
    void leTotalEstDonneAuModele() throws Exception {
        McpGateway mcp = mock(McpGateway.class);
        when(mcp.call("ebank-service", "getAccountsByCustomer", Map.of("customerId", 1L), CustomerTools.Account[].class))
                .thenReturn(new ObjectMapper().readValue("""
                        [{"id":"CC-1","type":"COURANT","balance":11500.00,"currency":"MAD","customer":{"id":1}},
                         {"id":"CE-1","type":"EPARGNE","balance":45000.00,"currency":"MAD","customer":{"id":1}}]
                        """, CustomerTools.Account[].class));

        // Texte exact reçu par le modèle
        String result = ToolCallbacks.from(new CustomerTools(mcp, 1L))[0].call("{}");

        assertEquals(56500, new ObjectMapper().readTree(result).get("soldeTotal").asInt());
        assertTrue(result.contains("CC-1") && result.contains("CE-1"), result);
    }
}
