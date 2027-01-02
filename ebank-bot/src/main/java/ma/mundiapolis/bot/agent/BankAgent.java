package ma.mundiapolis.bot.agent;

import ma.mundiapolis.bot.mcp.McpGateway;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.stereotype.Service;
import reactor.core.publisher.Flux;

/** L'agent IA. REST, Telegram et Discord passent tous par cette classe. */
@Service
public class BankAgent {

    private static final Logger log = LoggerFactory.getLogger(BankAgent.class);

    private static final String COMMUN = """
            Tu es l'assistant d'une banque marocaine. Réponds en français, simplement et brièvement.
            N'invente jamais un nom, un numéro de compte ou un montant.
            Si un outil échoue, explique le problème. Refuse poliment les sujets sans lien avec la banque.
            """;

    private static final String CONSEILLER = COMMUN + """
            Tu parles à un conseiller de la banque.
            Pour toute question sur un client, un compte ou un solde, utilise toujours les outils.
            Si tu connais seulement le nom d'un client, cherche d'abord son identifiant.
            Avant un dépôt, un retrait ou un virement, répète l'opération et demande une confirmation.
            """;

    private static final String CLIENT = COMMUN + """
            Tu parles à un client de la banque. Pour ses comptes et ses soldes, utilise l'outil mesComptes.
            Ne calcule jamais un total toi-même : recopie la valeur soldeTotal donnée par l'outil.
            Tu n'as accès à aucun autre client. Une demande de crédit se dépose dans la page « Mes crédits »
            de l'application ou avec la commande /credit dans Telegram : tu ne peux pas la déposer toi-même.
            """;

    private static final String INCONNU = COMMUN + """
            Cette personne n'est pas identifiée : tu n'as accès à aucune donnée. Pour ses comptes,
            dis-lui de se connecter à l'application E-Bank, ou d'associer son compte Telegram avec /lier.
            """;

    private static final String INDISPONIBLE =
            "L'assistant est indisponible. Vérifiez que le modèle IA et les micro-services sont démarrés.";

    private final ChatClient chatClient;
    private final ToolCallbackProvider mcpTools;
    private final McpGateway mcp;

    public BankAgent(ChatClient.Builder builder, ChatMemory memory, ToolCallbackProvider mcpTools, McpGateway mcp) {
        this.mcpTools = mcpTools;
        this.mcp = mcp;
        this.chatClient = builder
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(memory).build())
                .build();
    }

    /** conversationId sépare la mémoire de chaque utilisateur. */
    public String ask(ChatUser user, String conversationId, String question) {
        try {
            String answer = prompt(user, conversationId, question).call().content();
            return answer == null || answer.isBlank() ? "Je n'ai pas pu répondre, reformulez la question." : answer;
        } catch (RuntimeException e) {
            log.error("Erreur de l'agent", e);
            return INDISPONIBLE;
        }
    }

    /** Même question, mais la réponse arrive morceau par morceau (stream() au lieu de call()). */
    public Flux<String> askStream(ChatUser user, String conversationId, String question) {
        return prompt(user, conversationId, question).stream().content()
                .onErrorResume(e -> {
                    log.error("Erreur de l'agent", e);
                    return Flux.just(INDISPONIBLE);
                });
    }

    /** Les instructions et surtout les outils dépendent de la personne : c'est le code qui limite l'IA. */
    private ChatClient.ChatClientRequestSpec prompt(ChatUser user, String conversationId, String question) {
        var prompt = chatClient.prompt()
                .user(question)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId));
        if (user.conseiller()) {
            mcp.reconnectAll();
            return prompt.system(CONSEILLER).toolCallbacks(mcpTools);
        }
        if (user.customerId() != null) {
            return prompt.system(CLIENT).tools(new CustomerTools(mcp, user.customerId()));
        }
        return prompt.system(INCONNU);
    }
}
