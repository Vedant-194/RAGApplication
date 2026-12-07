package com.rag.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;

import com.rag.model.ChatRequest;
import com.rag.model.ChatResponse;
import com.rag.model.Citation;
import com.rag.model.EvaluationCase;
import com.rag.model.EvaluationRequest;
import com.rag.model.EvaluationResponse;
import org.junit.jupiter.api.Test;

/** Verifies evaluation responses and their aggregate metrics. */
class EvaluationServiceTest {

    @Test
    void evaluateComputesGroundingCoverageAndLatencyMetrics() {
        ChatService chatService = mock(ChatService.class);
        when(chatService.chat(any(ChatRequest.class))).thenReturn(new ChatResponse(
                "Spring AI connects Java applications to LLMs and vector stores.",
                "eval-1",
                "ollama",
                List.of(new Citation("manual-note", "text/plain", "Spring AI connects Java apps.", 0.91)),
                Instant.now()));

        EvaluationService evaluationService = new EvaluationService(chatService);

        EvaluationResponse response = evaluationService.evaluate(new EvaluationRequest(List.of(
                new EvaluationCase(
                        "What does Spring AI connect Java apps to?",
                        "Spring AI connects Java applications to LLMs and vector stores.",
                        "eval-1",
                        "ollama"))));

        assertThat(response.totalCases()).isEqualTo(1);
        assertThat(response.groundedRate()).isEqualTo(1.0);
        assertThat(response.averageExpectedTermCoverage()).isEqualTo(1.0);
        assertThat(response.averageLatencyMillis()).isGreaterThanOrEqualTo(0);
        assertThat(response.results().get(0).citationCount()).isEqualTo(1);
        assertThat(response.results().get(0).grounded()).isTrue();
    }
}
