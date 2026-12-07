package com.rag.service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.time.Instant;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.ai.document.Document;
import org.springframework.ai.reader.TextReader;
import org.springframework.ai.reader.tika.TikaDocumentReader;
import org.springframework.ai.transformer.splitter.TokenTextSplitter;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.core.io.Resource;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

/** Parses, chunks, and indexes text and uploaded documents. */
@Service
public class DocumentIngestionService {

    private final VectorStore vectorStore;
    private final TokenTextSplitter textSplitter = TokenTextSplitter.builder()
            .withChunkSize(50)
            .withMinChunkSizeChars(50)
            .build();

    public DocumentIngestionService(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    public IngestionResult ingestText(String content, String source) {
        if (!StringUtils.hasText(content)) {
            throw new IllegalArgumentException("Document content must not be blank");
        }

        Document document = new Document(content, metadata(source, "text/plain"));
        List<Document> chunks = this.textSplitter.apply(List.of(document));
        this.vectorStore.add(chunks);

        return new IngestionResult(sourceName(source), chunks.size(), Instant.now());
    }

    public IngestionResult ingestFile(MultipartFile file) throws IOException {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Uploaded file must not be empty");
        }

        Resource resource = namedResource(file);
        List<Document> documents = isTextFile(file.getOriginalFilename())
                ? new TextReader(resource).read()
                : new TikaDocumentReader(resource).read();

        List<Document> enrichedDocuments = documents.stream()
                .map(document -> new Document(document.getText(), metadata(file.getOriginalFilename(), file.getContentType())))
                .toList();

        List<Document> chunks = this.textSplitter.apply(enrichedDocuments);
        this.vectorStore.add(chunks);

        return new IngestionResult(sourceName(file.getOriginalFilename()), chunks.size(), Instant.now());
    }

    private Resource namedResource(MultipartFile file) throws IOException {
        byte[] bytes = file.getBytes();
        String filename = sourceName(file.getOriginalFilename());
        return new ByteArrayResource(bytes) {
            @Override
            public String getFilename() {
                return filename;
            }
        };
    }

    private boolean isTextFile(String filename) {
        return StringUtils.hasText(filename)
                && filename.toLowerCase(Locale.ROOT).endsWith(".txt");
    }

    private Map<String, Object> metadata(String source, String contentType) {
        return Map.of(
                "source", sourceName(source),
                "contentType", StringUtils.hasText(contentType) ? contentType : "application/octet-stream",
                "ingestedAt", Instant.now().toString());
    }

    private String sourceName(String source) {
        return StringUtils.hasText(source) ? source : "manual-input";
    }

    /** Summarizes the result of indexing one document source. */
    public record IngestionResult(String source, int chunksAdded, Instant timestamp) {
    }
}
