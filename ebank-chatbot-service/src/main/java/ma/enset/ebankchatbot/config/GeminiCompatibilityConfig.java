package ma.enset.ebankchatbot.config;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import org.springframework.boot.web.client.RestClientCustomizer;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;
import org.springframework.http.client.ClientHttpRequestInterceptor;

/**
 * Profil "gemini" uniquement.
 *
 * Les modèles Gemini 3 exigent qu'on leur renvoie une "thought signature" avec chaque appel
 * d'outil déjà fait (tool_calls de l'assistant). Spring AI 1.1.0, via l'API au format OpenAI,
 * ne transmet pas ce champ : Gemini répondrait 400. Cet intercepteur ajoute à ces appels la
 * valeur de contournement documentée par Google ("skip_thought_signature_validator").
 * Il ne touche qu'aux requêtes envoyées à generativelanguage.googleapis.com.
 */
@Configuration
@Profile("gemini")
public class GeminiCompatibilityConfig {

    private static final String GEMINI_HOST = "generativelanguage.googleapis.com";
    private static final String SKIP_SIGNATURE = "skip_thought_signature_validator";

    @Bean
    RestClientCustomizer geminiThoughtSignatureCustomizer(ObjectMapper mapper) {
        ClientHttpRequestInterceptor interceptor = (request, body, execution) -> {
            if (GEMINI_HOST.equals(request.getURI().getHost())
                    && request.getURI().getPath().endsWith("/chat/completions")) {
                body = addSignatures(mapper, body);
            }
            return execution.execute(request, body);
        };
        return builder -> builder.requestInterceptor(interceptor);
    }

    static byte[] addSignatures(ObjectMapper mapper, byte[] body) {
        try {
            JsonNode root = mapper.readTree(body);
            JsonNode messages = root.path("messages");
            boolean changed = false;
            for (JsonNode message : messages) {
                for (JsonNode toolCall : message.path("tool_calls")) {
                    if (toolCall instanceof ObjectNode call && !call.has("extra_content")) {
                        call.putObject("extra_content").putObject("google")
                                .put("thought_signature", SKIP_SIGNATURE);
                        changed = true;
                    }
                }
            }
            return changed ? mapper.writeValueAsBytes(root) : body;
        } catch (Exception e) {
            return body; // corps non JSON : on l'envoie tel quel
        }
    }
}
