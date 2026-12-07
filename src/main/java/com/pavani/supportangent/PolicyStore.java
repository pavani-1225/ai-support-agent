package com.pavani.supportangent;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.Metadata;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.googleai.GoogleAiEmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingMatch;
import dev.langchain4j.store.embedding.EmbeddingSearchRequest;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.EmbeddingStoreIngestor;
import dev.langchain4j.store.embedding.inmemory.InMemoryEmbeddingStore;
import jakarta.annotation.PostConstruct;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

@Component
public class PolicyStore {

    private final EmbeddingModel embeddingModel = GoogleAiEmbeddingModel.builder()
            .apiKey(System.getenv("GEMINI_API_KEY"))
            .modelName("gemini-embedding-001")
            .build();

    private final EmbeddingStore<TextSegment> store = new InMemoryEmbeddingStore<>();

    @PostConstruct
    public void load() {
        try {
            List<Document> documents = new ArrayList<>();
            Resource[] files = new PathMatchingResourcePatternResolver()
                    .getResources("classpath:policies/*.txt");
            for (Resource file : files) {
                String text = file.getContentAsString(StandardCharsets.UTF_8);
                documents.add(Document.from(text, Metadata.from("source", file.getFilename())));
            }
            EmbeddingStoreIngestor.builder()
                    .documentSplitter(DocumentSplitters.recursive(400, 60))
                    .embeddingModel(embeddingModel)
                    .embeddingStore(store)
                    .build()
                    .ingest(documents);
            System.out.println("Policy documents loaded: " + documents.size());
        } catch (Exception e) {
            System.out.println("Policy loading FAILED: " + e.getMessage());
        }
    }

    public List<EmbeddingMatch<TextSegment>> search(String query, int maxResults) {
        Embedding queryEmbedding = embeddingModel.embed(query).content();
        EmbeddingSearchRequest request = EmbeddingSearchRequest.builder()
                .queryEmbedding(queryEmbedding)
                .maxResults(maxResults)
                .build();
        return store.search(request).matches();
    }
}
