package ma.enset.ebankchatbot.rag;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.SimpleVectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.context.event.ApplicationReadyEvent;
import org.springframework.context.event.EventListener;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * Indexation RAG au démarrage : PDF lu page par page, découpé en morceaux, transformé en embeddings,
 * rangé dans le vector store puis sauvegardé dans vector-store.json. Si ce fichier existe déjà,
 * il est rechargé : les embeddings ne sont pas recalculés (ni payés) à chaque démarrage.
 */
@Component
public class DocumentIndexer {

    private static final Logger log = LoggerFactory.getLogger(DocumentIndexer.class);

    private final SimpleVectorStore vectorStore;
    private final String apiKey;
    private final File storeFile;
    private volatile boolean ready = false;

    public DocumentIndexer(SimpleVectorStore vectorStore,
                           @Value("${spring.ai.openai.api-key}") String apiKey,
                           @Value("${ebank.rag.vector-store-file}") String storeFile) {
        this.vectorStore = vectorStore;
        this.apiKey = apiKey;
        this.storeFile = new File(storeFile);
    }

    @EventListener(ApplicationReadyEvent.class)
    public void index() {
        if (apiKey == null || apiKey.isBlank() || "non-configuree".equals(apiKey)) {
            log.warn("RAG désactivé : OPENAI_API_KEY n'est pas définie");
            return;
        }
        try {
            if (storeFile.exists()) {
                vectorStore.load(storeFile);
                log.info("Index RAG rechargé depuis {}", storeFile.getAbsolutePath());
            } else {
                List<Document> chunks = new ArrayList<>();
                Resource[] pdfs = new PathMatchingResourcePatternResolver().getResources("classpath:docs/*.pdf");
                for (Resource pdf : pdfs) {
                    List<Document> pages = new PagePdfDocumentReader(pdf).get();
                    chunks.addAll(new TokenTextSplitter().apply(pages));
                    log.info("{} : {} pages", pdf.getFilename(), pages.size());
                }
                vectorStore.add(chunks);
                vectorStore.save(storeFile);
                log.info("Index RAG créé : {} morceaux, sauvegardé dans {}", chunks.size(), storeFile.getAbsolutePath());
            }
            ready = true;
        } catch (Exception e) {
            log.error("Indexation RAG impossible", e);
        }
    }

    public boolean isReady() {
        return ready;
    }
}
