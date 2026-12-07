package com.rag.model;

import jakarta.validation.constraints.NotBlank;

/** Carries a user's message and optional conversation and provider identifiers. */
public record ChatRequest(
        @NotBlank String message,
        String conversationId,
        String provider) {
}
