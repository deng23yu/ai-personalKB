package com.example.aikb.infrastructure.ai;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class MockAiClientTest {

    private final MockAiClient aiClient = new MockAiClient();

    @Test
    void chatShouldReturnAnswerAndTokenUsage() {
        AiAnswer answer = aiClient.chat("What is RAG?", List.of("Retrieval augmented generation"));

        assertThat(answer.getContent()).contains("What is RAG?").contains("1 context chunks");
        assertThat(answer.getPromptTokens()).isPositive();
        assertThat(answer.getCompletionTokens()).isPositive();
        assertThat(answer.getTotalTokens()).isEqualTo(answer.getPromptTokens() + answer.getCompletionTokens());
    }

    @Test
    void embeddingShouldReturnStableVector() {
        List<Double> first = aiClient.embedding("same text");
        List<Double> second = aiClient.embedding("same text");

        assertThat(first).hasSize(16);
        assertThat(first).isEqualTo(second);
    }
}
