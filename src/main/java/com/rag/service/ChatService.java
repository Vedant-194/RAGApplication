package com.rag.service;

import java.time.Instant;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

import com.rag.model.ChatStreamEvent;
import com.rag.model.ChatRequest;
import com.rag.model.ChatResponse;
import com.rag.model.Citation;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import reactor.core.publisher.Flux;

/** Routes conversational and document questions through their chat workflows. */
@Service
public class ChatService {

    private static final String DEFAULT_PROVIDER = "ollama";
    private static final int MAX_CONVERSATION_ID_LENGTH = 36;

    private final Map<String, ChatClient> chatClients;
    private final RetrievalService retrievalService;

    public ChatService(Map<String, ChatClient> chatClients, RetrievalService retrievalService) {
        this.chatClients = chatClients;
        this.retrievalService = retrievalService;
    }

    public ChatResponse chat(ChatRequest request) {
        ChatExecution execution = prepare(request);
        boolean conversational = isConversationalMessage(request.message());
        List<Citation> citations = conversational
                ? List.of()
                : this.retrievalService.findCitations(request.message());

        ChatClient selectedClient = conversational
                ? execution.generalChatClient()
                : execution.chatClient();
        String answer = selectedClient.prompt()
                .user(request.message())
                .advisors(advisor -> advisor.param(ChatMemory.CONVERSATION_ID, execution.conversationId()))
                .call()
                .content();

        return new ChatResponse(answer, execution.conversationId(), execution.provider(), citations, Instant.now());
    }

    public Flux<ChatStreamEvent> stream(ChatRequest request) {
        ChatExecution execution = prepare(request);
        boolean conversational = isConversationalMessage(request.message());
        List<Citation> citations = conversational
                ? List.of()
                : this.retrievalService.findCitations(request.message());
        ChatClient selectedClient = conversational
                ? execution.generalChatClient()
                : execution.chatClient();

        ChatStreamEvent metadata = new ChatStreamEvent(
                "metadata",
                null,
                execution.conversationId(),
                execution.provider(),
                citations);

        Flux<ChatStreamEvent> tokens = selectedClient.prompt()
                .user(request.message())
                .advisors(advisor -> advisor.param(ChatMemory.CONVERSATION_ID, execution.conversationId()))
                .stream()
                .content()
                .map(token -> new ChatStreamEvent("token", token, execution.conversationId(), execution.provider(), List.of()));

        ChatStreamEvent done = new ChatStreamEvent("done", null, execution.conversationId(), execution.provider(), List.of());
        return Flux.concat(Flux.just(metadata), tokens, Flux.just(done));
    }

    private ChatExecution prepare(ChatRequest request) {
        String provider = normalizeProvider(request.provider());
        ChatClient chatClient = this.chatClients.get(provider);
        if (chatClient == null) {
            throw new IllegalArgumentException("Unsupported AI provider: " + provider);
        }

        String conversationId = normalizeConversationId(request.conversationId());

        ChatClient generalChatClient = this.chatClients.get(provider + "General");
        if (generalChatClient == null) {
            throw new IllegalStateException("No conversational chat client configured for provider: " + provider);
        }

        return new ChatExecution(provider, conversationId, chatClient, generalChatClient);
    }

    private boolean isConversationalMessage(String message) {
        if (!StringUtils.hasText(message)) {
            return false;
        }

        String normalized = message.trim().toLowerCase(Locale.ROOT)
                .replaceAll("[.!?]+$", "")
                .replaceAll("\\s+", " ");
        return normalized.matches(
                "hi|hello|hey|good morning|good afternoon|good evening|how are you|how are you doing|"
                        + "what are you doing|who are you|what can you do|thanks|thank you|bye|goodbye");
    }

    String normalizeConversationId(String conversationId) {
        if (!StringUtils.hasText(conversationId)) {
            return UUID.randomUUID().toString();
        }

        String trimmedConversationId = conversationId.trim();
        if (trimmedConversationId.length() <= MAX_CONVERSATION_ID_LENGTH) {
            return trimmedConversationId;
        }

        return UUID.nameUUIDFromBytes(trimmedConversationId.getBytes(StandardCharsets.UTF_8)).toString();
    }

    private String normalizeProvider(String provider) {
        if (!StringUtils.hasText(provider)) {
            return DEFAULT_PROVIDER;
        }
        return provider.trim().toLowerCase(Locale.ROOT);
    }

    private record ChatExecution(
            String provider,
            String conversationId,
            ChatClient chatClient,
            ChatClient generalChatClient) {
    }
}
