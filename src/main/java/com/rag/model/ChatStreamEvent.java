package com.rag.model;

import java.util.List;

public record ChatStreamEvent(
        String type,
        String content,
        String conversationId,
        String provider,
        List<Citation> citations) {
}
