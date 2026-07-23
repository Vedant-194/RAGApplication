package com.rag.model;

import java.time.Instant;
import java.util.List;

public record ChatResponse(
        String answer,
        String conversationId,
        String provider,
        List<Citation> citations,
        Instant timestamp) {
}
