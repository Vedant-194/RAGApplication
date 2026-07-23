package com.rag.model;

import java.util.List;

public record EvaluationResult(
        String question,
        String expectedAnswer,
        String actualAnswer,
        String conversationId,
        String provider,
        List<Citation> citations,
        int citationCount,
        double expectedTermCoverage,
        long latencyMillis,
        boolean grounded) {
}
