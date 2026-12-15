package com.shubham.documind.config;

import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.embedding.onnx.allminilml6v2.AllMiniLmL6V2EmbeddingModel;
import dev.langchain4j.model.ollama.OllamaChatModel;
import dev.langchain4j.model.openai.OpenAiChatModel;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.inmemory.InMemoryEmbeddingStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Duration;

/**
 * Wires the AI building blocks.
 *
 * <ul>
 *   <li>Embedding model: all-MiniLM-L6-v2 runs locally (ONNX), so no API key is needed for search.</li>
 *   <li>Vector store: in-memory store of 384-dimension embeddings.</li>
 *   <li>Chat LLM: chosen with {@code documind.llm.provider} = openai | ollama | none.
 *       With "none" the API still works and returns the most relevant passages (extractive mode).</li>
 * </ul>
 */
@Configuration
public class AiConfig {

    @Bean
    public EmbeddingModel embeddingModel() {
        return new AllMiniLmL6V2EmbeddingModel();
    }

    @Bean
    public EmbeddingStore<TextSegment> embeddingStore() {
        return new InMemoryEmbeddingStore<>();
    }

    @Bean
    @ConditionalOnProperty(name = "documind.llm.provider", havingValue = "openai")
    public ChatLanguageModel openAiChatModel(
            @Value("${documind.llm.openai.api-key}") String apiKey,
            @Value("${documind.llm.openai.model:gpt-4o-mini}") String model) {
        return OpenAiChatModel.builder()
                .apiKey(apiKey)
                .modelName(model)
                .temperature(0.2)
                .timeout(Duration.ofSeconds(60))
                .build();
    }

    @Bean
    @ConditionalOnProperty(name = "documind.llm.provider", havingValue = "ollama")
    public ChatLanguageModel ollamaChatModel(
            @Value("${documind.llm.ollama.base-url:http://localhost:11434}") String baseUrl,
            @Value("${documind.llm.ollama.model:llama3.2}") String model) {
        return OllamaChatModel.builder()
                .baseUrl(baseUrl)
                .modelName(model)
                .temperature(0.2)
                .timeout(Duration.ofSeconds(120))
                .build();
    }
}
