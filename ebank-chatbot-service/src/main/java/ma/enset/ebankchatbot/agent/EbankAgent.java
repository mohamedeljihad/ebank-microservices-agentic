package ma.enset.ebankchatbot.agent;

import ma.enset.ebankchatbot.rag.DocumentIndexer;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.memory.MessageWindowChatMemory;
import org.springframework.ai.tool.ToolCallbackProvider;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.stereotype.Service;
import org.springframework.util.MimeTypeUtils;

/**
 * L'agent E-Bank. La « tête » : le LLM et sa mémoire. Le « corps » : les 9 outils MCP des micro-services.
 * Spring AI gère la boucle ReAct : le LLM choisit un outil, observe le résultat, recommence ou répond.
 * Les connaissances stables (frais, taux, plafonds) viennent du guide PDF par RAG.
 */
@Service
public class EbankAgent {

    private static final String SYSTEM_PROMPT = """
            Tu es l'assistant de la banque E-Bank. Réponds dans la langue de l'utilisateur (français ou arabe).
            - Pour les données qui changent (clients, comptes, soldes), utilise TOUJOURS les outils :
              n'invente jamais un client, un compte ou un montant.
            - Pour les règles de la banque (frais, taux, plafonds, découvert), appuie-toi sur les extraits
              du guide des produits fournis dans le contexte.
            - Présente les listes de comptes ou de clients sous forme de tableau Markdown.
            - Si l'utilisateur envoie une image (chèque, relevé…), décris ce que tu vois avant de répondre.
            - Si une information est introuvable, dis-le simplement.
            """;

    private final ChatClient chatClient;
    private final QuestionAnswerAdvisor ragAdvisor;
    private final DocumentIndexer documentIndexer;
    private final boolean configured;

    public EbankAgent(ChatClient.Builder builder, ToolCallbackProvider mcpTools, SimpleVectorStore vectorStore,
                      DocumentIndexer documentIndexer, @Value("${spring.ai.openai.api-key}") String apiKey) {
        ChatMemory chatMemory = MessageWindowChatMemory.builder().maxMessages(20).build();
        this.chatClient = builder
                .defaultSystem(SYSTEM_PROMPT)
                .defaultToolCallbacks(mcpTools)
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                .build();
        this.ragAdvisor = QuestionAnswerAdvisor.builder(vectorStore)
                .searchRequest(SearchRequest.builder().topK(4).similarityThreshold(0.5).build())
                .build();
        this.documentIndexer = documentIndexer;
        this.configured = apiKey != null && !apiKey.isBlank() && !"non-configuree".equals(apiKey);
    }

    public String ask(String conversationId, String question) {
        return ask(conversationId, question, null);
    }

    /** @param image photo JPEG facultative (Telegram) : le modèle gpt-4o-mini est multimodal. */
    public String ask(String conversationId, String question, byte[] image) {
        if (!configured) {
            return "Agent non configuré : définissez la variable d'environnement OPENAI_API_KEY.";
        }
        ChatClient.ChatClientRequestSpec request = chatClient.prompt()
                .user(user -> {
                    user.text(question);
                    if (image != null) user.media(MimeTypeUtils.IMAGE_JPEG, new ByteArrayResource(image));
                })
                .advisors(a -> a.param(ChatMemory.CONVERSATION_ID, conversationId));
        if (documentIndexer.isReady()) {
            request = request.advisors(ragAdvisor);
        }
        return request.call().content();
    }
}
