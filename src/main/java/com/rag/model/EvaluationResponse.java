package com.rag.model;

import java.time.Instant;
import java.util.List;

public record EvaluationResponse(
        List<EvaluationResult> results,
        int totalCases,
        double averageExpectedTermCoverage,
        double groundedRate,
        long averageLatencyMillis,
        Instant timestamp) {
}
