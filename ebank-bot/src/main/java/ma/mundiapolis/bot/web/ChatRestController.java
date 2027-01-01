package ma.mundiapolis.bot.web;

import ma.mundiapolis.bot.agent.BankAgent;
import ma.mundiapolis.bot.agent.ChatUser;
import ma.mundiapolis.security.CurrentUser;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import reactor.core.publisher.Flux;

import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/chat")
@PreAuthorize("hasAnyRole('CLIENT', 'CONSEILLER')")
public class ChatRestController {

    public record ChatRequest(String conversationId, String message) {
    }

    public record ChatResponse(String answer) {
    }

    public record ToolInfo(String name, String description) {
    }

    private final BankAgent agent;
    private final ToolCallbackProvider mcpTools;

    public ChatRestController(BankAgent agent, ToolCallbackProvider mcpTools) {
        this.agent = agent;
        this.mcpTools = mcpTools;
    }

    @PostMapping
    public ChatResponse chat(@RequestBody ChatRequest request, Authentication authentication) {
        if (request.message() == null || request.message().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le message est vide");
        }
        String id = request.conversationId() == null ? "defaut" : request.conversationId();
        return new ChatResponse(agent.ask(user(authentication), memoryId("rest", id, authentication), request.message()));
    }

    /** Réponse en streaming pour Angular. nosniff évite que Chrome retienne le début du texte. */
    @GetMapping(value = "/stream", produces = "text/plain;charset=UTF-8")
    public ResponseEntity<Flux<String>> stream(@RequestParam String query,
                                               @RequestParam(defaultValue = "defaut") String conversationId,
                                               Authentication authentication) {
        if (query.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le message est vide");
        }
        return ResponseEntity.ok()
                .header("X-Content-Type-Options", "nosniff")
                .body(agent.askStream(user(authentication), memoryId("web", conversationId, authentication), query));
    }

    /** Outils reçus des micro-services : permet de vérifier MCP sans utiliser le modèle IA. */
    @GetMapping("/tools")
    @PreAuthorize("hasRole('CONSEILLER')")
    public List<ToolInfo> tools() {
        return Arrays.stream(mcpTools.getToolCallbacks())
                .map(ToolCallback::getToolDefinition)
                .map(t -> new ToolInfo(t.name(), t.description()))
                .toList();
    }

    private static ChatUser user(Authentication authentication) {
        CurrentUser user = CurrentUser.of(authentication);
        return new ChatUser(user.customerId(), user.name(), user.conseiller());
    }

    /** Le nom de l'utilisateur fait partie de la clé : personne ne peut lire la conversation d'un autre. */
    private static String memoryId(String channel, String id, Authentication authentication) {
        return channel + "-" + authentication.getName() + "-" + id;
    }
}
