package com.shubham.documind.service;

import com.shubham.documind.dto.ChatResponse;
import com.shubham.documind.dto.DocumentInfo;
import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.chat.ChatLanguageModel;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.model.embedding.onnx.allminilml6v2.AllMiniLmL6V2EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.inmemory.InMemoryEmbeddingStore;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.ObjectProvider;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Runs the real local embedding model (no network, no API key) against an in-memory vector store.
 */
class RagChatServiceTest {

    private static EmbeddingModel embeddingModel;

    private DocumentIngestionService ingestionService;
    private ObjectProvider<ChatLanguageModel> chatModelProvider;
    private RagChatService ragChatService;

    @BeforeAll
    static void loadModel() {
        embeddingModel = new AllMiniLmL6V2EmbeddingModel();
    }

    @BeforeEach
    @SuppressWarnings("unchecked")
    void setUp() {
        EmbeddingStore<TextSegment> store = new InMemoryEmbeddingStore<>();
        ingestionService = new DocumentIngestionService(embeddingModel, store, 300, 50);
        chatModelProvider = mock(ObjectProvider.class);
        ragChatService = new RagChatService(embeddingModel, store, chatModelProvider, ingestionService, 0.3, 3);
    }

    @Test
    void ingestSplitsDocumentIntoChunks() {
        DocumentInfo info = ingestionService.ingest(Document.from(leavePolicy()), "hr-policy.txt");

        assertThat(info.chunks()).isGreaterThan(1);
        assertThat(info.fileName()).isEqualTo("hr-policy.txt");
        assertThat(ingestionService.listDocuments()).hasSize(1);
    }

    @Test
    void extractiveModeReturnsMostRelevantPassage() {
        ingestionService.ingest(Document.from(leavePolicy()), "hr-policy.txt");
        when(chatModelProvider.getIfAvailable()).thenReturn(null);

        ChatResponse response = ragChatService.ask("How many days of annual leave do employees get?", 3);

        assertThat(response.mode()).isEqualTo("extractive");
        assertThat(response.answer()).contains("24 days");
        assertThat(response.sources()).isNotEmpty();
        assertThat(response.sources().get(0).fileName()).isEqualTo("hr-policy.txt");
    }

    @Test
    void generativeModeSendsRetrievedContextToLlm() {
        ingestionService.ingest(Document.from(leavePolicy()), "hr-policy.txt");
        ChatLanguageModel chatModel = mock(ChatLanguageModel.class);
        when(chatModel.generate(anyString())).thenReturn("Employees get 24 days of annual leave (hr-policy.txt).");
        when(chatModelProvider.getIfAvailable()).thenReturn(chatModel);

        ChatResponse response = ragChatService.ask("How much annual leave do I get?", null);

        assertThat(response.mode()).isEqualTo("generative");
        assertThat(response.answer()).contains("24 days");
        verify(chatModel).generate(org.mockito.ArgumentMatchers.contains("annual leave"));
    }

    @Test
    void askingBeforeUploadIsRejected() {
        assertThatThrownBy(() -> ragChatService.ask("anything", null))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Upload at least one document");
    }

    @Test
    void promptContainsContextAndGuardrail() {
        String prompt = RagChatService.buildPrompt("What is X?",
                java.util.List.of(new com.shubham.documind.dto.SourceChunk("a.txt", "X is a test.", 0.9)));

        assertThat(prompt).contains("[a.txt]").contains("X is a test.").contains(RagChatService.NO_ANSWER);
    }

    private static String leavePolicy() {
        return """
                Annual leave policy.
                Every full-time employee gets 24 days of paid annual leave per calendar year.
                Unused annual leave of up to 10 days can be carried forward to the next year.

                Work from home policy.
                Employees may work from home two days a week with their manager's approval.
                The company provides a laptop and reimburses internet costs up to 1,000 rupees per month.

                Travel policy.
                Business travel must be booked through the internal travel portal at least 7 days in advance.
                Hotel costs are reimbursed up to 4,000 rupees per night in metro cities.
                """;
    }
}
