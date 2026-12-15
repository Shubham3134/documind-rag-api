package com.shubham.documind.service;

import com.shubham.documind.dto.ChatResponse;
import com.shubham.documind.dto.SourceChunk;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingMatch;
import dev.langchain4j.store.embedding.EmbeddingSearchRequest;
import dev.langchain4j.store.embedding.EmbeddingStore;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Retrieval-Augmented Generation:
 * embed the question -> find the most similar chunks -> ask the LLM to answer using only those chunks.
 */
@Service
public class RagChatService {

    static final String NO_ANSWER = "I could not find this in the uploaded documents.";

    private static final String PROMPT_TEMPLATE = """
            You are a helpful assistant that answers questions about the user's documents.
            Answer the question using ONLY the context below.
            If the context does not contain the answer, reply exactly: "%s"
            Keep the answer short and mention the file name you used.

            Context:
            %s

            Question: %s
            Answer:""";

    private final EmbeddingModel embeddingModel;
    private final EmbeddingStore<TextSegment> embeddingStore;
    private final ObjectProvider<ChatLanguageModel> chatModelProvider;
    private final DocumentIngestionService ingestionService;
    private final double minScore;
    private final int defaultTopK;

    public RagChatService(EmbeddingModel embeddingModel,
                          EmbeddingStore<TextSegment> embeddingStore,
                          ObjectProvider<ChatLanguageModel> chatModelProvider,
                          DocumentIngestionService ingestionService,
                          @Value("${documind.retrieval.min-score:0.5}") double minScore,
                          @Value("${documind.retrieval.top-k:4}") int defaultTopK) {
        this.embeddingModel = embeddingModel;
        this.embeddingStore = embeddingStore;
        this.chatModelProvider = chatModelProvider;
        this.ingestionService = ingestionService;
        this.minScore = minScore;
        this.defaultTopK = defaultTopK;
    }

    public ChatResponse ask(String question, Integer topK) {
        long start = System.currentTimeMillis();
        if (!ingestionService.hasDocuments()) {
            throw new IllegalArgumentException("Upload at least one document before asking questions");
        }

        List<SourceChunk> sources = retrieve(question, topK == null ? defaultTopK : topK);
        if (sources.isEmpty()) {
            return new ChatResponse(NO_ANSWER, "none", sources, System.currentTimeMillis() - start);
        }

        ChatLanguageModel chatModel = chatModelProvider.getIfAvailable();
        if (chatModel == null) {
            // Extractive mode: no LLM configured, return the best passage as the answer.
            return new ChatResponse(sources.get(0).text(), "extractive", sources, System.currentTimeMillis() - start);
        }

        String answer = chatModel.generate(buildPrompt(question, sources));
        return new ChatResponse(answer.trim(), "generative", sources, System.currentTimeMillis() - start);
    }

    /** Semantic search over the vector store. */
    List<SourceChunk> retrieve(String question, int topK) {
        Embedding queryEmbedding = embeddingModel.embed(question).content();
        EmbeddingSearchRequest request = EmbeddingSearchRequest.builder()
                .queryEmbedding(queryEmbedding)
                .maxResults(topK)
                .minScore(minScore)
                .build();

        List<EmbeddingMatch<TextSegment>> matches = embeddingStore.search(request).matches();
        return matches.stream()
                .map(m -> new SourceChunk(
                        m.embedded().metadata().getString(DocumentIngestionService.FILE_NAME),
                        m.embedded().text(),
                        Math.round(m.score() * 1000) / 1000.0))
                .toList();
    }

    static String buildPrompt(String question, List<SourceChunk> sources) {
        String context = sources.stream()
                .map(s -> "[" + s.fileName() + "]\n" + s.text())
                .collect(Collectors.joining("\n---\n"));
        return PROMPT_TEMPLATE.formatted(NO_ANSWER, context, question);
    }
}
