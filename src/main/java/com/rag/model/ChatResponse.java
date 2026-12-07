package com.rag.model;

import java.time.Instant;
import java.util.List;

/** Returns an assistant answer together with conversation metadata and citations. */
public record ChatResponse(
        String answer,
        String conversationId,
        String provider,
        List<Citation> citations,
        Instant timestamp) {
}
