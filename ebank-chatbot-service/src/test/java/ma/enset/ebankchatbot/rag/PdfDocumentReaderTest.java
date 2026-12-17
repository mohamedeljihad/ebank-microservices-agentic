package ma.enset.ebankchatbot.rag;

import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;
import org.springframework.ai.reader.pdf.PagePdfDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.core.io.ClassPathResource;

import java.util.List;
import java.util.stream.Collectors;

import static org.assertj.core.api.Assertions.assertThat;

/** Première étape du RAG, sans appeler le LLM : lire et découper le guide PDF. */
class PdfDocumentReaderTest {

    @Test
    void readsAndSplitsTheProductGuide() {
        List<Document> pages = new PagePdfDocumentReader(new ClassPathResource("docs/guide-produits-ebank.pdf")).get();
        List<Document> chunks = new TokenTextSplitter().apply(pages);

        String text = chunks.stream().map(Document::getText).collect(Collectors.joining(" "));
        assertThat(pages).isNotEmpty();
        assertThat(chunks).isNotEmpty();
        assertThat(text).contains("2,5").contains("MAD").contains("plafonds");
    }
}
