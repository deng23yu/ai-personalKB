package com.example.aikb.doc.worker;

import com.example.aikb.infrastructure.ai.AiClient;
import java.util.List;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

@Service
@ConditionalOnProperty(prefix = "app.ai", name = "provider", havingValue = "openai-compatible")
public class OpenAiCompatibleEmbeddingService implements EmbeddingService {

    private final AiClient aiClient;

    public OpenAiCompatibleEmbeddingService(AiClient aiClient) {
        this.aiClient = aiClient;
    }

    @Override
    public List<Double> embed(String text) {
        return aiClient.embedding(text);
    }
}
