package com.rag.model;

import jakarta.validation.constraints.NotBlank;

/** Defines a question and expected answer for one evaluation run. */
public record EvaluationCase(
        @NotBlank String question,
        String expectedAnswer,
        String conversationId,
        String provider) {
}
