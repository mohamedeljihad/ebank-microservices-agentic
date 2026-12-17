package ma.enset.customerservice.mcp;

import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.tool.method.MethodToolCallbackProvider;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/** Enregistre les méthodes @Tool auprès du serveur MCP. */
@Configuration
public class McpServerConfig {
    @Bean
    public ToolCallbackProvider customerToolCallbacks(CustomerTools customerTools) {
        return MethodToolCallbackProvider.builder().toolObjects(customerTools).build();
    }
}
