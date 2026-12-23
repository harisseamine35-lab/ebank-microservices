package ma.mundiapolis.bot.web;

import ma.mundiapolis.bot.agent.BankAgent;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/chat")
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
    public ChatResponse chat(@RequestBody ChatRequest request) {
        if (request.message() == null || request.message().isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Le message est vide");
        }
        String id = request.conversationId() == null ? "defaut" : request.conversationId();
        return new ChatResponse(agent.ask("rest-" + id, request.message()));
    }

    /** Outils reçus des micro-services : permet de vérifier MCP sans utiliser le modèle IA. */
    @GetMapping("/tools")
    public List<ToolInfo> tools() {
        return Arrays.stream(mcpTools.getToolCallbacks())
                .map(ToolCallback::getToolDefinition)
                .map(t -> new ToolInfo(t.name(), t.description()))
                .toList();
    }
}
