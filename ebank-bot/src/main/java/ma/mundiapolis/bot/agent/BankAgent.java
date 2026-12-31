package ma.mundiapolis.bot.agent;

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

    private static final String INSTRUCTIONS = """
            Tu es l'assistant d'une banque marocaine. Réponds en français, simplement et brièvement.
            Pour toute question sur un client, un compte ou un solde, utilise toujours les outils.
            N'invente jamais un nom, un numéro de compte ou un montant.
            Si tu connais seulement le nom d'un client, cherche d'abord son identifiant.
            Avant un dépôt, un retrait ou un virement, répète l'opération et demande une confirmation.
            Si un outil échoue, explique le problème. Refuse poliment les sujets sans lien avec la banque.
            """;

    private static final String INDISPONIBLE =
            "L'assistant est indisponible. Vérifiez que le modèle IA et les micro-services sont démarrés.";

    private final ChatClient chatClient;

    public BankAgent(ChatClient.Builder builder, ChatMemory memory, ToolCallbackProvider mcpTools) {
        this.chatClient = builder
                .defaultSystem(INSTRUCTIONS)
                .defaultToolCallbacks(mcpTools)
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(memory).build())
                .build();
    }

    /** conversationId sépare la mémoire de chaque utilisateur. */
    public String ask(String conversationId, String question) {
        try {
            String answer = chatClient.prompt()
                    .user(question)
                    .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                    .call()
                    .content();
            return answer == null || answer.isBlank() ? "Je n'ai pas pu répondre, reformulez la question." : answer;
        } catch (RuntimeException e) {
            log.error("Erreur de l'agent", e);
            return INDISPONIBLE;
        }
    }

    /** Même question, mais la réponse arrive morceau par morceau (stream() au lieu de call()). */
    public Flux<String> askStream(String conversationId, String question) {
        return chatClient.prompt()
                .user(question)
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId))
                .stream()
                .content()
                .onErrorResume(e -> {
                    log.error("Erreur de l'agent", e);
                    return Flux.just(INDISPONIBLE);
                });
    }
}
