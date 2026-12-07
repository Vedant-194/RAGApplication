package com.rag.model;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

/** Contains the evaluation cases submitted for a single run. */
public record EvaluationRequest(
        @Valid @NotEmpty List<EvaluationCase> cases) {
}
