package ma.enset.ebankchatbot.web;

import ma.enset.ebankchatbot.agent.EbankAgent;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Client REST du chatbot.
 * GET  /chat?query=...&conversationId=...  : question à l'agent
 * GET  /tools                               : les outils MCP découverts
 * POST /tools/{nom}  (corps JSON)           : appelle un outil MCP directement, sans LLM
 */
@RestController
public class ChatRestController {

    private final EbankAgent agent;
    private final ToolCallbackProvider mcpTools;

    public ChatRestController(EbankAgent agent, ToolCallbackProvider mcpTools) {
        this.agent = agent;
        this.mcpTools = mcpTools;
    }

    @GetMapping(value = "/chat", produces = "text/plain;charset=UTF-8")
    public String chat(@RequestParam String query, @RequestParam(defaultValue = "web") String conversationId) {
        return agent.ask(conversationId, query);
    }

    @GetMapping("/tools")
    public List<Map<String, String>> tools() {
        return Arrays.stream(mcpTools.getToolCallbacks())
                .map(tool -> Map.of(
                        "name", tool.getToolDefinition().name(),
                        "description", tool.getToolDefinition().description()))
                .toList();
    }

    @PostMapping(value = "/tools/{name}", produces = "application/json;charset=UTF-8")
    public ResponseEntity<String> callTool(@PathVariable String name, @RequestBody(required = false) String arguments) {
        Optional<ToolCallback> tool = Arrays.stream(mcpTools.getToolCallbacks())
                .filter(t -> t.getToolDefinition().name().equals(name)
                        || t.getToolDefinition().name().endsWith("_" + name))
                .findFirst();
        if (tool.isEmpty()) {
            return ResponseEntity.notFound().build();
        }
        return ResponseEntity.ok(tool.get().call(arguments == null || arguments.isBlank() ? "{}" : arguments));
    }
}
