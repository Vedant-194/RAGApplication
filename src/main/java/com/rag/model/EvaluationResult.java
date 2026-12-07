package com.rag.model;

import java.util.List;

/** Captures the answer and quality metrics for one evaluated question. */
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
