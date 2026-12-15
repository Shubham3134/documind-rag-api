package com.shubham.documind.service;

import com.shubham.documind.dto.DocumentInfo;
import com.shubham.documind.exception.UnsupportedFileTypeException;
import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.DocumentParser;
import dev.langchain4j.data.document.DocumentSplitter;
import dev.langchain4j.data.document.parser.TextDocumentParser;
import dev.langchain4j.data.document.parser.apache.pdfbox.ApachePdfBoxDocumentParser;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.data.embedding.Embedding;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Ingestion pipeline: parse file -> split into overlapping chunks -> embed each chunk -> store in the vector store.
 */
@Service
public class DocumentIngestionService {

    public static final String FILE_NAME = "file_name";
    public static final String DOCUMENT_ID = "document_id";

    private static final Logger log = LoggerFactory.getLogger(DocumentIngestionService.class);

    private final EmbeddingModel embeddingModel;
    private final EmbeddingStore<TextSegment> embeddingStore;
    private final DocumentSplitter splitter;
    private final Map<String, DocumentInfo> documents = new ConcurrentHashMap<>();

    public DocumentIngestionService(EmbeddingModel embeddingModel,
                                    EmbeddingStore<TextSegment> embeddingStore,
                                    @Value("${documind.chunk.size:800}") int chunkSize,
                                    @Value("${documind.chunk.overlap:150}") int chunkOverlap) {
        this.embeddingModel = embeddingModel;
        this.embeddingStore = embeddingStore;
        // Recursive splitter: tries paragraphs, then lines, then sentences, then words.
        this.splitter = DocumentSplitters.recursive(chunkSize, chunkOverlap);
    }

    /** Parses, chunks, embeds and stores one uploaded file. */
    public DocumentInfo ingest(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Please upload a non-empty file");
        }
        String fileName = file.getOriginalFilename() == null ? "document" : file.getOriginalFilename();
        DocumentParser parser = parserFor(fileName);

        try (InputStream in = file.getInputStream()) {
            return ingest(parser.parse(in), fileName);
        } catch (IOException e) {
            throw new IllegalArgumentException("Could not read file " + fileName, e);
        }
    }

    /** Indexes an already-parsed document. Also used by tests and for plain-text input. */
    public DocumentInfo ingest(Document document, String fileName) {
        String text = document.text();
        if (text == null || text.isBlank()) {
            throw new IllegalArgumentException("No text could be extracted from " + fileName);
        }

        String documentId = UUID.randomUUID().toString();
        document.metadata().put(FILE_NAME, fileName);
        document.metadata().put(DOCUMENT_ID, documentId);

        List<TextSegment> segments = splitter.split(document);
        List<Embedding> embeddings = embeddingModel.embedAll(segments).content();
        embeddingStore.addAll(embeddings, segments);

        DocumentInfo info = new DocumentInfo(documentId, fileName, segments.size(), text.length(), Instant.now());
        documents.put(documentId, info);
        log.info("Indexed '{}' as {} chunks ({} characters)", fileName, segments.size(), text.length());
        return info;
    }

    /** Lists indexed documents, newest first. */
    public List<DocumentInfo> listDocuments() {
        return documents.values().stream()
                .sorted(Comparator.comparing(DocumentInfo::uploadedAt).reversed())
                .toList();
    }

    public boolean hasDocuments() {
        return !documents.isEmpty();
    }

    private DocumentParser parserFor(String fileName) {
        String name = fileName.toLowerCase(Locale.ROOT);
        if (name.endsWith(".pdf")) {
            return new ApachePdfBoxDocumentParser();
        }
        if (name.endsWith(".txt") || name.endsWith(".md")) {
            return new TextDocumentParser();
        }
        throw new UnsupportedFileTypeException("Only .pdf, .txt and .md files are supported (got " + fileName + ")");
    }
}
