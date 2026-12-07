package com.rag.model;

import java.time.Instant;
import java.util.List;

/** Reports aggregate evaluation metrics and the results for individual cases. */
public record EvaluationResponse(
        List<EvaluationResult> results,
        int totalCases,
        double averageExpectedTermCoverage,
        double groundedRate,
        long averageLatencyMillis,
        Instant timestamp) {
}
