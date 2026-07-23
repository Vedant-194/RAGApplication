package com.rag.model;

public record Citation(
        String source,
        String contentType,
        String snippet,
        Double score) {
}
