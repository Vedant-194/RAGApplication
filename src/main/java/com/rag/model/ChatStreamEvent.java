package com.rag.model;

import java.util.List;

/** Represents metadata, answer tokens, or completion in a streamed chat response. */
public record ChatStreamEvent(
        String type,
        String content,
        String conversationId,
        String provider,
        List<Citation> citations) {
}
