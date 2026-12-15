# DocuMind: AI Document Q&A API (RAG with Java + Spring Boot)

[![CI](https://github.com/Shubham3134/documind-rag-api/actions/workflows/ci.yml/badge.svg)](https://github.com/Shubham3134/documind-rag-api/actions/workflows/ci.yml)

DocuMind is a REST API that lets you upload PDF or text documents and ask questions about them in plain English.
It uses **Retrieval-Augmented Generation (RAG)**: the answer is written by a Large Language Model (LLM) using only
the most relevant passages from your documents, so answers stay grounded and cite their source file.

Built with **Java 17, Spring Boot 3, LangChain4j, OpenAI / Ollama (Llama 3.2), vector embeddings, Docker and JUnit 5**.

## Features

- Upload PDF, TXT or Markdown files through a REST endpoint (multipart upload, 20 MB limit)
- Ingestion pipeline: Apache PDFBox text extraction, recursive chunking (800 characters, 150 overlap), embeddings, vector store
- Local embedding model (all-MiniLM-L6-v2, 384 dimensions, ONNX): semantic search works with no API key
- Pluggable LLM: OpenAI (`gpt-4o-mini`), a free local model through Ollama (`llama3.2`), or `none` for extractive answers
- Prompt guardrail: the model must answer from the retrieved context or say it could not find the answer
- Each answer returns its source passages, similarity scores and latency
- Input validation and RFC 7807 error responses (`@RestControllerAdvice`)
- Swagger UI / OpenAPI docs, Spring Boot Actuator health check
- Unit and web-layer tests with JUnit 5, Mockito and MockMvc; GitHub Actions CI
- Multi-stage Dockerfile and Docker Compose setup with Ollama

## Architecture

```
            Upload (PDF/TXT)                                   Question
                  |                                                |
                  v                                                v
   +---------------------------+                    +---------------------------+
   | DocumentIngestionService  |                    |      RagChatService       |
   | 1. parse (Apache PDFBox)  |                    | 1. embed question         |
   | 2. split into chunks      |                    | 2. top-k similarity search|
   | 3. embed (MiniLM, local)  |---> Vector Store <-| 3. build grounded prompt  |
   | 4. store embeddings       |    (in-memory)     | 4. LLM writes the answer  |
   +---------------------------+                    +---------------------------+
                                                                   |
                                                    OpenAI / Ollama (Llama 3.2) / none
```

## Tech stack

| Layer | Technology |
|-------|------------|
| Language | Java 17 |
| Framework | Spring Boot 3.3 (Web, Validation, Actuator) |
| AI / LLM | LangChain4j, OpenAI API, Ollama (Llama 3.2) |
| Embeddings | all-MiniLM-L6-v2 (local ONNX model) |
| Vector store | LangChain4j in-memory embedding store (cosine similarity) |
| Parsing | Apache PDFBox |
| API docs | springdoc-openapi (Swagger UI) |
| Testing | JUnit 5, Mockito, MockMvc, AssertJ |
| DevOps | Docker, Docker Compose, GitHub Actions, Maven |

## Run locally

Requirements: Java 17+ and Maven 3.9+.

```bash
git clone https://github.com/Shubham3134/documind-rag-api.git
cd documind-rag-api

# Option A: no API key (extractive answers)
mvn spring-boot:run

# Option B: OpenAI
LLM_PROVIDER=openai OPENAI_API_KEY=sk-... mvn spring-boot:run

# Option C: free local LLM with Docker + Ollama
docker compose up -d
docker compose exec ollama ollama pull llama3.2
```

Open Swagger UI at http://localhost:8080/swagger-ui.html

## API

| Method | Endpoint | Description |
|--------|----------|-------------|
| POST | `/api/documents` | Upload a file (`multipart/form-data`, field `file`) |
| GET | `/api/documents` | List indexed documents |
| POST | `/api/chat` | Ask a question: `{"question": "...", "topK": 4}` |
| GET | `/actuator/health` | Health check |

```bash
curl -F "file=@company-policy.pdf" http://localhost:8080/api/documents

curl -X POST http://localhost:8080/api/chat \
     -H "Content-Type: application/json" \
     -d '{"question": "How many days of annual leave do employees get?"}'
```

Example response:

```json
{
  "answer": "Employees get 24 days of paid annual leave per year (company-policy.pdf).",
  "mode": "generative",
  "sources": [
    { "fileName": "company-policy.pdf", "text": "Every full-time employee gets 24 days...", "score": 0.71 }
  ],
  "latencyMs": 1430
}
```

## Configuration

| Variable | Default | Meaning |
|----------|---------|---------|
| `LLM_PROVIDER` | `none` | `openai`, `ollama` or `none` |
| `OPENAI_API_KEY` | | OpenAI key (when provider is `openai`) |
| `OPENAI_MODEL` | `gpt-4o-mini` | OpenAI chat model |
| `OLLAMA_BASE_URL` | `http://localhost:11434` | Ollama server |
| `OLLAMA_MODEL` | `llama3.2` | Ollama model |

Chunk size, overlap, top-k and minimum similarity score are in `src/main/resources/application.yml`.

## Tests

```bash
mvn test
```

`RagChatServiceTest` runs the real local embedding model against an in-memory vector store (no network needed),
and `ChatControllerTest` checks the REST layer and request validation with MockMvc.

## Roadmap

- Persistent vector store (PostgreSQL + pgvector)
- Streaming answers with Server-Sent Events
- Conversation memory for follow-up questions
- Simple React chat UI

## Author

**Shubham Kumar Singh** · [GitHub](https://github.com/Shubham3134) · [LinkedIn](https://www.linkedin.com/in/shubham-kumar-singh-103218254)

## License

MIT
