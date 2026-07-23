package com.rag.model;

import jakarta.validation.constraints.NotBlank;

public record EvaluationCase(
        @NotBlank String question,
        String expectedAnswer,
        String conversationId,
        String provider) {
}
