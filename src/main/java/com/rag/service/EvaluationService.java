package com.rag.service;

import java.time.Instant;
import java.util.Arrays;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

import com.rag.model.ChatRequest;
import com.rag.model.ChatResponse;
import com.rag.model.EvaluationCase;
import com.rag.model.EvaluationRequest;
import com.rag.model.EvaluationResponse;
import com.rag.model.EvaluationResult;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

/** Runs evaluation cases and aggregates answer quality and latency metrics. */
@Service
public class EvaluationService {

    private final ChatService chatService;

    public EvaluationService(ChatService chatService) {
        this.chatService = chatService;
    }

    public EvaluationResponse evaluate(EvaluationRequest request) {
        var results = request.cases().stream()
                .map(this::evaluateCase)
                .toList();

        double averageCoverage = results.stream()
                .mapToDouble(EvaluationResult::expectedTermCoverage)
                .average()
                .orElse(0.0);
        double groundedRate = results.stream()
                .filter(EvaluationResult::grounded)
                .count() / (double) results.size();
        long averageLatency = Math.round(results.stream()
                .mapToLong(EvaluationResult::latencyMillis)
                .average()
                .orElse(0.0));

        return new EvaluationResponse(
                results,
                results.size(),
                round(averageCoverage),
                round(groundedRate),
                averageLatency,
                Instant.now());
    }

    private EvaluationResult evaluateCase(EvaluationCase evaluationCase) {
        String conversationId = StringUtils.hasText(evaluationCase.conversationId())
                ? evaluationCase.conversationId()
                : UUID.randomUUID().toString();

        long startedAt = System.nanoTime();
        ChatResponse response = this.chatService.chat(new ChatRequest(
                evaluationCase.question(),
                conversationId,
                evaluationCase.provider()));
        long latencyMillis = (System.nanoTime() - startedAt) / 1_000_000;

        return new EvaluationResult(
                evaluationCase.question(),
                evaluationCase.expectedAnswer(),
                response.answer(),
                response.conversationId(),
                response.provider(),
                response.citations(),
                response.citations().size(),
                expectedTermCoverage(evaluationCase.expectedAnswer(), response.answer()),
                latencyMillis,
                !response.citations().isEmpty());
    }

    private double expectedTermCoverage(String expectedAnswer, String actualAnswer) {
        Set<String> expectedTerms = significantTerms(expectedAnswer);
        if (expectedTerms.isEmpty()) {
            return 0.0;
        }

        Set<String> actualTerms = significantTerms(actualAnswer);
        long matched = expectedTerms.stream()
                .filter(actualTerms::contains)
                .count();
        return round(matched / (double) expectedTerms.size());
    }

    private Set<String> significantTerms(String text) {
        if (!StringUtils.hasText(text)) {
            return Set.of();
        }

        return Arrays.stream(text.toLowerCase(Locale.ROOT).split("[^a-z0-9]+"))
                .filter(StringUtils::hasText)
                .filter(term -> term.length() > 3)
                .collect(Collectors.toSet());
    }

    private double round(double value) {
        return Math.round(value * 100.0) / 100.0;
    }
}
