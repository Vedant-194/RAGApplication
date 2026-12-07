package com.rag.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import com.rag.model.ChatRequest;
import com.rag.model.ChatResponse;
import com.rag.model.Citation;
import org.junit.jupiter.api.Test;
import org.springframework.ai.chat.client.ChatClient;

/** Verifies chat routing, conversation handling, and response behavior. */
class ChatServiceTest {

    @Test
    @SuppressWarnings("unchecked")
    void chatReturnsAnswerWithConversationProviderAndCitations() {
        ChatClient chatClient = mock(ChatClient.class, RETURNS_DEEP_STUBS);
        RetrievalService retrievalService = mock(RetrievalService.class);
        List<Citation> citations = List.of(new Citation("manual-note", "text/plain", "Spring AI connects Java apps.", 0.9));

        when(retrievalService.findCitations("What is Spring AI?")).thenReturn(citations);
        when(chatClient.prompt()
                .user(anyString())
                .advisors(any(Consumer.class))
                .call()
                .content()).thenReturn("Spring AI connects Java apps to LLMs.");

        ChatService chatService = new ChatService(Map.of("ollama", chatClient), retrievalService);

        ChatResponse response = chatService.chat(new ChatRequest("What is Spring AI?", "demo-1", "ollama"));

        assertThat(response.answer()).isEqualTo("Spring AI connects Java apps to LLMs.");
        assertThat(response.conversationId()).isEqualTo("demo-1");
        assertThat(response.provider()).isEqualTo("ollama");
        assertThat(response.citations()).isEqualTo(citations);
        assertThat(response.timestamp()).isBeforeOrEqualTo(Instant.now());
    }

    @Test
    void chatRejectsUnsupportedProvider() {
        ChatService chatService = new ChatService(Map.of(), mock(RetrievalService.class));

        assertThatThrownBy(() -> chatService.chat(new ChatRequest("Hello", null, "missing")))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Unsupported AI provider");
    }

    @Test
    void normalizeConversationIdKeepsIdsWithinJdbcSchemaLimit() {
        ChatService chatService = new ChatService(Map.of(), mock(RetrievalService.class));
        String longConversationId = "evaluation-conversation-id-that-is-too-long-for-the-chat-memory-table";

        String normalized = chatService.normalizeConversationId(longConversationId);

        assertThat(normalized).hasSize(36);
        assertThat(chatService.normalizeConversationId(longConversationId)).isEqualTo(normalized);
    }
}
