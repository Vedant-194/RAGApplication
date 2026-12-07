package com.rag.service;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.rag.model.Citation;
import org.junit.jupiter.api.Test;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.ai.vectorstore.filter.Filter;

/** Verifies retrieval results are mapped to source citations. */
class RetrievalServiceTest {

    @Test
    void findCitationsReturnsMetadataAndTrimmedSnippet() {
        FakeVectorStore vectorStore = new FakeVectorStore(List.of(new Document(
                "Spring AI helps Java teams build retrieval augmented generation applications with vector stores and LLMs.",
                Map.of("source", "spring-ai-note", "contentType", "text/plain"))));
        RetrievalService retrievalService = new RetrievalService(vectorStore);

        List<Citation> citations = retrievalService.findCitations("What does Spring AI help with?");

        assertThat(citations).hasSize(1);
        assertThat(citations.get(0).source()).isEqualTo("spring-ai-note");
        assertThat(citations.get(0).contentType()).isEqualTo("text/plain");
        assertThat(citations.get(0).snippet()).contains("retrieval augmented generation");
        assertThat(vectorStore.lastRequest.getQuery()).isEqualTo("What does Spring AI help with?");
        assertThat(vectorStore.lastRequest.getTopK()).isEqualTo(4);
    }

    @Test
    void findCitationsReturnsEmptyListForBlankQuestion() {
        RetrievalService retrievalService = new RetrievalService(new FakeVectorStore(List.of()));

        assertThat(retrievalService.findCitations(" ")).isEmpty();
    }

    private static final class FakeVectorStore implements VectorStore {

        private final List<Document> documents;
        private SearchRequest lastRequest;

        private FakeVectorStore(List<Document> documents) {
            this.documents = new ArrayList<>(documents);
        }

        @Override
        public void add(List<Document> documents) {
            this.documents.addAll(documents);
        }

        @Override
        public void delete(List<String> idList) {
        }

        @Override
        public void delete(Filter.Expression expression) {
        }

        @Override
        public List<Document> similaritySearch(SearchRequest request) {
            this.lastRequest = request;
            return this.documents;
        }
    }
}
