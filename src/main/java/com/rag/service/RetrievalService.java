package com.rag.service;

import java.util.List;
import java.util.Map;

import com.rag.model.Citation;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/** Searches indexed documents and formats the matching passages as citations. */
@Service
public class RetrievalService {

    private static final int TOP_K = 4;
    private static final int MAX_SNIPPET_LENGTH = 260;

    private final VectorStore vectorStore;

    public RetrievalService(VectorStore vectorStore) {
        this.vectorStore = vectorStore;
    }

    public List<Citation> findCitations(String question) {
        if (!StringUtils.hasText(question)) {
            return List.of();
        }

        SearchRequest request = SearchRequest.builder()
                .query(question)
                .topK(TOP_K)
                .similarityThresholdAll()
                .build();

        return this.vectorStore.similaritySearch(request).stream()
                .map(this::toCitation)
                .toList();
    }

    private Citation toCitation(Document document) {
        Map<String, Object> metadata = document.getMetadata();
        return new Citation(
                value(metadata.get("source"), "unknown-source"),
                value(metadata.get("contentType"), "application/octet-stream"),
                snippet(document.getText()),
                document.getScore());
    }

    private String snippet(String text) {
        if (!StringUtils.hasText(text)) {
            return "";
        }

        String normalized = text.replaceAll("\\s+", " ").trim();
        if (normalized.length() <= MAX_SNIPPET_LENGTH) {
            return normalized;
        }
        return normalized.substring(0, MAX_SNIPPET_LENGTH - 3) + "...";
    }

    private String value(Object value, String fallback) {
        return value == null || !StringUtils.hasText(value.toString()) ? fallback : value.toString();
    }
}
