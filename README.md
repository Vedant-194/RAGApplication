# Enterprise RAG Knowledge Assistant

Spring Boot + Spring AI RAG application with local Ollama models, document ingestion, source-grounded chat, streaming responses, JDBC chat memory, Swagger/OpenAPI docs, a static frontend UI, and a first-pass RAG evaluation dashboard.

## What This Project Shows

- RAG backend using Spring Boot 3.4.2 and Spring AI 1.0.8
- Local LLM and embedding support through Ollama
- Text and file ingestion with chunking
- Vector retrieval through `SimpleVectorStore`
- Source citations returned with chat answers
- Streaming chat through server-sent events
- MySQL-backed JDBC conversation memory
- Swagger/OpenAPI documentation
- Static portfolio UI served by Spring Boot
- Automatically generated conversation IDs with a one-click new conversation action
- Separate handling for common small-talk messages and document-grounded questions
- Initial RAG evaluation metrics
- Focused automated tests

## Tech Stack

- Java 17+
- Maven
- Spring Boot 3.4.2
- Spring AI 1.0.8
- Ollama
- MySQL 8.0 through Docker Compose
- Apache Tika document reader
- Springdoc OpenAPI / Swagger UI
- HTML, CSS, and vanilla JavaScript frontend

## Prerequisites

- Java 17+
- Maven, or the local Maven wrapper distribution listed below
- Docker Desktop running
- Ollama running at `http://localhost:11434`
- Required Ollama models:

```powershell
ollama pull codellama
ollama pull mxbai-embed-large
```

The current configuration uses:

```text
Chat model: codellama
Embedding model: mxbai-embed-large
```

For better general-purpose answers later, pull a model such as `llama3` and update `spring.ai.ollama.chat.options.model` in `src/main/resources/application.yml`.

## Run The App

Start MySQL:

```powershell
docker compose up -d mysql
```

Run Spring Boot:

```powershell
mvn spring-boot:run
```

If `mvn` is not on PATH, use the Maven installed on this machine:

```powershell
& 'C:\Users\bhatt\.m2\wrapper\dists\apache-maven-3.9.14-bin\1cb7fhup6b5n3bed6kckbrnspv\apache-maven-3.9.14\bin\mvn.cmd' spring-boot:run
```

Open the UI:

```text
http://localhost:8080/
```

Open Swagger:

```text
http://localhost:8080/swagger-ui/index.html
```

Note: `http://127.0.0.1:8081/index.html` was only used as a temporary static preview during development. The real UI should run from `http://localhost:8080/` so it can call the backend APIs.

## Frontend UI

The frontend lives in:

```text
src/main/resources/static/
```

It includes:

- Chat tab with normal and streaming chat
- Source citation display
- Document ingestion tab for pasted text and uploaded files
- Evaluation dashboard tab with metrics
- Swagger UI link
- Automatic conversation ID management for the current browser tab
- A new-conversation action to start with fresh chat history

Common greetings and assistant-oriented questions use a conversational response path. Questions about ingested content continue through document retrieval and source-grounded answering.

No npm build step is required. Spring Boot serves the files automatically.

## API Endpoints

### Ingest Text

```powershell
Invoke-RestMethod http://localhost:8080/api/documents/text `
  -Method Post `
  -ContentType "application/json" `
  -Body '{"content":"Spring AI helps Java applications connect to LLMs and vector stores.","source":"manual-note"}'
```

Expected response:

```json
{
  "source": "manual-note",
  "chunksAdded": 1,
  "timestamp": "..."
}
```

### Upload Files

```powershell
curl.exe -F "files=@C:\path\to\document.pdf" http://localhost:8080/api/documents/files
```

Supported files include `.txt`, `.pdf`, `.docx`, and other Apache Tika-readable formats.

### Chat With Citations

```powershell
Invoke-RestMethod http://localhost:8080/api/chat `
  -Method Post `
  -ContentType "application/json" `
  -Body '{"message":"What does Spring AI help with?","conversationId":"demo-1"}'
```

Expected response shape:

```json
{
  "answer": "Spring AI connects Java apps to LLMs and vector stores.",
  "conversationId": "demo-1",
  "provider": "ollama",
  "citations": [
    {
      "source": "manual-note",
      "contentType": "text/plain",
      "snippet": "Spring AI helps Java applications connect to LLMs and vector stores.",
      "score": 0.91
    }
  ],
  "timestamp": "..."
}
```

### Streaming Chat

```powershell
Invoke-WebRequest http://localhost:8080/api/chat/stream `
  -Method Post `
  -ContentType "application/json" `
  -Body '{"message":"What does Spring AI help with?","conversationId":"demo-1"}'
```

The stream emits server-sent events with these event payload types:

- `metadata`: conversation ID, provider, and citations
- `token`: streamed answer text
- `done`: stream completion marker

### RAG Evaluation

```powershell
Invoke-RestMethod http://localhost:8080/api/evaluations `
  -Method Post `
  -ContentType "application/json" `
  -Body '{"cases":[{"question":"What does Spring AI connect Java apps to?","expectedAnswer":"Spring AI connects Java applications to LLMs and vector stores."}]}'
```

The evaluation response includes:

- total cases
- grounded rate
- expected-term coverage
- average latency
- per-question citation count
- actual answer

## Postman Demo Flow

Create a Postman environment:

```text
baseUrl = http://localhost:8080
conversationId = postman-demo-1
```

Run these in order:

1. `POST {{baseUrl}}/api/documents/text`
2. `POST {{baseUrl}}/api/chat`
3. `POST {{baseUrl}}/api/chat/stream`
4. `POST {{baseUrl}}/api/documents/files`
5. `POST {{baseUrl}}/api/evaluations`

Sample text ingestion body:

```json
{
  "content": "Spring AI connects Java apps to LLMs and vector stores.",
  "source": "postman-smoke-test"
}
```

Sample chat body:

```json
{
  "message": "What does Spring AI connect Java apps to?",
  "conversationId": "{{conversationId}}"
}
```

Sample evaluation body:

```json
{
  "cases": [
    {
      "question": "What does Spring AI connect Java apps to?",
      "expectedAnswer": "Spring AI connects Java applications to LLMs and vector stores."
    }
  ]
}
```

## Run Tests

```powershell
mvn test
```

Or with the local Maven path:

```powershell
& 'C:\Users\bhatt\.m2\wrapper\dists\apache-maven-3.9.14-bin\1cb7fhup6b5n3bed6kckbrnspv\apache-maven-3.9.14\bin\mvn.cmd' test
```


Current tests cover:

- chat response citations and provider validation
- retrieval citation mapping
- evaluation metric calculation

## Important Limitations

- Vector storage is currently in-memory through `SimpleVectorStore`; ingested documents do not survive application restarts.
- Citations are produced by a separate pre-generation similarity search, while `QuestionAnswerAdvisor` also performs retrieval for answer grounding.
- The evaluation dashboard uses deterministic first-pass metrics, not an LLM judge.
- Live app startup requires Docker Desktop, MySQL, Ollama, and the configured models.

MySQL stores conversation history in a named Docker volume. The vector store is in memory, so indexed documents must be ingested again after an application restart.

## Recommended Next Improvements

- Replace `SimpleVectorStore` with PGVector
- Add controller integration tests
- Add structured JSON error responses
- Add user authentication and user-specific document isolation
- Add OpenAI or Anthropic providers behind the existing provider registry
- Add LLM-as-judge or embedding-based RAG evaluation
