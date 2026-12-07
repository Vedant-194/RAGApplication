package com.rag.config;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.List;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.MessageChatMemoryAdvisor;
import org.springframework.ai.chat.client.advisor.SafeGuardAdvisor;
import org.springframework.ai.chat.client.advisor.vectorstore.QuestionAnswerAdvisor;
import org.springframework.ai.chat.memory.ChatMemory;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.util.StreamUtils;

/** Configures chat clients, conversation memory, retrieval, and model safety. */
@Configuration
@EnableConfigurationProperties(AiConfig.RagSafetyProperties.class)
public class AiConfig {

    private static final PromptTemplate GROUNDED_QUESTION_ANSWER_PROMPT = new PromptTemplate("""
            {query}

            Answer the question using only the document excerpts inside <context>.

            <context>
            {question_answer_context}
            </context>

            Rules:
            - Answer only when the context explicitly contains the required information.
            - Do not infer, guess, or add a likely answer from general knowledge.
            - If the context does not explicitly answer the question, respond exactly:
              I do not know from the provided documents.
            """);

    @Bean("ollama")
    public ChatClient ollamaChatClient(
            ChatModel chatModel,
            ChatMemory chatMemory,
            VectorStore vectorStore,
            ResourceLoader resourceLoader,
            RagSafetyProperties safetyProperties) {

        return ChatClient.builder(chatModel)
                .defaultSystem(loadSystemPrompt(resourceLoader))
                .defaultAdvisors(
                        new SafeGuardAdvisor(
                                safetyProperties.blockedWords(),
                                safetyProperties.failureResponse(),
                                0),
                        MessageChatMemoryAdvisor.builder(chatMemory).build(),
                        QuestionAnswerAdvisor.builder(vectorStore)
                                .searchRequest(SearchRequest.builder()
                                        .topK(4)
                                        .similarityThreshold(0.55)
                                        .build())
                                .promptTemplate(GROUNDED_QUESTION_ANSWER_PROMPT)
                                .build())
                .build();
    }

    @Bean("ollamaGeneral")
    public ChatClient ollamaGeneralChatClient(ChatModel chatModel, ChatMemory chatMemory) {
        return ChatClient.builder(chatModel)
                .defaultSystem("""
                        You are a friendly assistant in a document question-answering application.
                        Reply naturally and briefly to greetings, small talk, and questions about what you can do.
                        Be clear that you are an AI assistant and do not claim physical activities or experiences.
                        For questions about the user's documents, explain that you can answer those using the
                        documents they have added.
                        """)
                .defaultAdvisors(MessageChatMemoryAdvisor.builder(chatMemory).build())
                .build();
    }

    private String loadSystemPrompt(ResourceLoader resourceLoader) {
        Resource resource = resourceLoader.getResource("classpath:prompts/rag-system-prompt.st");
        try (var inputStream = resource.getInputStream()) {
            return StreamUtils.copyToString(inputStream, StandardCharsets.UTF_8);
        }
        catch (IOException ex) {
            throw new IllegalStateException("Unable to load RAG system prompt", ex);
        }
    }

    /** Holds configurable safeguards for model-generated responses. */
    @ConfigurationProperties(prefix = "rag.safety")
    public record RagSafetyProperties(
            List<String> blockedWords,
            String failureResponse) {

        public RagSafetyProperties {
            blockedWords = blockedWords == null ? List.of() : blockedWords;
            failureResponse = failureResponse == null || failureResponse.isBlank()
                    ? "I cannot help with that request."
                    : failureResponse;
        }
    }
}
