package com.rag.model;

import java.util.List;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;

public record EvaluationRequest(
        @Valid @NotEmpty List<EvaluationCase> cases) {
}
