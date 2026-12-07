package com.rag.model;

/** Identifies a retrieved source passage used to ground an answer. */
public record Citation(
        String source,
        String contentType,
        String snippet,
        Double score) {
}
