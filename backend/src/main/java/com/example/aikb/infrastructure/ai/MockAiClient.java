package com.example.aikb.infrastructure.ai;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

@Component
@ConditionalOnProperty(prefix = "app.ai", name = "provider", havingValue = "mock", matchIfMissing = true)
public class MockAiClient implements AiClient {

    @Override
    public AiAnswer chat(String prompt, List<String> contexts) {
        int contextCount = contexts == null ? 0 : contexts.size();
        String answer = "Mock answer for prompt: " + prompt + " with " + contextCount + " context chunks.";
        return new AiAnswer(answer, estimateTokens(prompt), estimateTokens(answer));
    }

    @Override
    public List<Double> embedding(String text) {
        List<Double> vector = new ArrayList<>(16);
        int seed = text == null ? 0 : text.hashCode();
        for (int i = 0; i < 16; i++) {
            vector.add(((seed >> (i % 16)) & 0xff) / 255.0);
        }
        return vector;
    }

    private int estimateTokens(String text) {
        return text == null ? 0 : Math.max(1, text.length() / 4);
    }
}
