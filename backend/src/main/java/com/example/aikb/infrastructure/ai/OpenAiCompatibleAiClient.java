package com.example.aikb.infrastructure.ai;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.stream.Stream;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
@ConditionalOnProperty(prefix = "app.ai", name = "provider", havingValue = "openai-compatible")
public class OpenAiCompatibleAiClient implements AiClient {

    private final AiProviderProperties properties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public OpenAiCompatibleAiClient(AiProviderProperties properties, ObjectMapper objectMapper) {
        this(properties, objectMapper, HttpClient.newBuilder()
                .connectTimeout(properties.timeout())
                .build());
    }

    OpenAiCompatibleAiClient(AiProviderProperties properties, ObjectMapper objectMapper, HttpClient httpClient) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.httpClient = httpClient;
    }

    @Override
    public AiAnswer chat(String prompt, List<String> contexts) {
        requireText(properties.getModel(), "app.ai.model");
        Map<String, Object> request = chatRequest(prompt, contexts);

        JsonNode root = post("/chat/completions", request);
        String content = root.path("choices").path(0).path("message").path("content").asText();
        if (!StringUtils.hasText(content)) {
            throw new AiProviderException("AI chat response content is empty");
        }
        JsonNode usage = root.path("usage");
        int promptTokens = usage.path("prompt_tokens").asInt(estimateTokens(prompt));
        int completionTokens = usage.path("completion_tokens").asInt(estimateTokens(content));
        int totalTokens = usage.path("total_tokens").asInt(promptTokens + completionTokens);

        AiAnswer answer = new AiAnswer();
        answer.setContent(content);
        answer.setPromptTokens(promptTokens);
        answer.setCompletionTokens(completionTokens);
        answer.setTotalTokens(totalTokens);
        return answer;
    }

    @Override
    public AiAnswer chatStream(String prompt, List<String> contexts, Consumer<String> deltaConsumer) {
        requireText(properties.getModel(), "app.ai.model");
        Map<String, Object> request = chatRequest(prompt, contexts);
        request.put("stream", true);
        request.put("stream_options", Map.of("include_usage", true));

        StringBuilder content = new StringBuilder();
        int[] usage = new int[] { estimateTokens(prompt), 0, 0 };
        streamPost("/chat/completions", request, root -> {
            JsonNode usageNode = root.path("usage");
            if (!usageNode.isMissingNode() && !usageNode.isNull()) {
                usage[0] = usageNode.path("prompt_tokens").asInt(usage[0]);
                usage[1] = usageNode.path("completion_tokens").asInt(usage[1]);
                usage[2] = usageNode.path("total_tokens").asInt(usage[0] + usage[1]);
            }
            String delta = root.path("choices").path(0).path("delta").path("content").asText();
            if (StringUtils.hasText(delta)) {
                content.append(delta);
                if (deltaConsumer != null) {
                    deltaConsumer.accept(delta);
                }
            }
        });

        if (!StringUtils.hasText(content)) {
            throw new AiProviderException("AI chat stream response content is empty");
        }
        AiAnswer answer = new AiAnswer();
        answer.setContent(content.toString());
        answer.setPromptTokens(usage[0]);
        answer.setCompletionTokens(usage[1] > 0 ? usage[1] : estimateTokens(answer.getContent()));
        answer.setTotalTokens(usage[2] > 0 ? usage[2] : answer.getPromptTokens() + answer.getCompletionTokens());
        return answer;
    }

    @Override
    public List<Double> embedding(String text) {
        requireText(properties.getEmbeddingModel(), "app.ai.embedding-model");
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("model", properties.getEmbeddingModel());
        request.put("input", text == null ? "" : text);

        JsonNode root = post("/embeddings", request);
        JsonNode embedding = root.path("data").path(0).path("embedding");
        if (!embedding.isArray() || embedding.isEmpty()) {
            throw new AiProviderException("AI embedding response vector is empty");
        }
        List<Double> vector = new ArrayList<>(embedding.size());
        for (JsonNode value : embedding) {
            vector.add(value.asDouble());
        }
        return vector;
    }

    private JsonNode post(String path, Map<String, Object> payload) {
        requireText(properties.getBaseUrl(), "app.ai.base-url");
        try {
            String body = objectMapper.writeValueAsString(payload);
            HttpRequest.Builder builder = HttpRequest.newBuilder()
                    .uri(URI.create(url(path)))
                    .timeout(properties.timeout())
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body));
            if (StringUtils.hasText(properties.getApiKey())) {
                builder.header("Authorization", "Bearer " + properties.getApiKey());
            }
            HttpResponse<String> response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new AiProviderException("AI provider request failed, status=" + response.statusCode()
                        + ", body=" + truncate(response.body(), 500));
            }
            return objectMapper.readTree(response.body());
        } catch (IOException ex) {
            throw new AiProviderException("AI provider request failed", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new AiProviderException("AI provider request interrupted", ex);
        }
    }

    private void streamPost(String path, Map<String, Object> payload, Consumer<JsonNode> eventConsumer) {
        requireText(properties.getBaseUrl(), "app.ai.base-url");
        try {
            String body = objectMapper.writeValueAsString(payload);
            HttpRequest.Builder builder = HttpRequest.newBuilder()
                    .uri(URI.create(url(path)))
                    .timeout(properties.timeout())
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(body));
            if (StringUtils.hasText(properties.getApiKey())) {
                builder.header("Authorization", "Bearer " + properties.getApiKey());
            }
            HttpResponse<Stream<String>> response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofLines());
            if (response.statusCode() < 200 || response.statusCode() >= 300) {
                throw new AiProviderException("AI provider stream request failed, status=" + response.statusCode());
            }
            try (Stream<String> lines = response.body()) {
                lines.map(String::trim)
                        .filter(line -> line.startsWith("data:"))
                        .map(line -> line.substring("data:".length()).trim())
                        .takeWhile(data -> !"[DONE]".equals(data))
                        .filter(StringUtils::hasText)
                        .map(this::readJson)
                        .forEach(eventConsumer);
            }
        } catch (IOException ex) {
            throw new AiProviderException("AI provider stream request failed", ex);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new AiProviderException("AI provider stream request interrupted", ex);
        }
    }

    private JsonNode readJson(String data) {
        try {
            return objectMapper.readTree(data);
        } catch (IOException ex) {
            throw new AiProviderException("AI provider stream response is invalid", ex);
        }
    }

    private Map<String, Object> chatRequest(String prompt, List<String> contexts) {
        Map<String, Object> request = new LinkedHashMap<>();
        request.put("model", properties.getModel());
        request.put("temperature", properties.getTemperature());
        request.put("messages", List.of(
                Map.of("role", "system", "content", systemPrompt()),
                Map.of("role", "user", "content", userPrompt(prompt, contexts))
        ));
        return request;
    }

    private String url(String path) {
        String baseUrl = properties.getBaseUrl().trim();
        if (baseUrl.endsWith("/")) {
            baseUrl = baseUrl.substring(0, baseUrl.length() - 1);
        }
        return baseUrl + path;
    }

    private String systemPrompt() {
        return "You are a personal knowledge base assistant. Answer only from the provided context when possible. "
                + "If the context is insufficient, say what is missing. Keep the answer clear and concise.";
    }

    private String userPrompt(String question, List<String> contexts) {
        StringBuilder builder = new StringBuilder();
        builder.append("Question:\n").append(question == null ? "" : question).append("\n\n");
        builder.append("Context:\n");
        if (contexts == null || contexts.isEmpty()) {
            builder.append("No context was retrieved.");
            return builder.toString();
        }

        int remaining = Math.max(1000, properties.getMaxContextChars());
        for (int i = 0; i < contexts.size() && remaining > 0; i++) {
            String context = contexts.get(i);
            if (!StringUtils.hasText(context)) {
                continue;
            }
            String normalized = context.replaceAll("\\s+", " ").trim();
            String slice = normalized.length() <= remaining ? normalized : normalized.substring(0, remaining);
            builder.append("[").append(i + 1).append("] ").append(slice).append("\n");
            remaining -= slice.length();
        }
        return builder.toString();
    }

    private void requireText(String value, String propertyName) {
        if (!StringUtils.hasText(value)) {
            throw new AiProviderException(propertyName + " must be configured");
        }
    }

    private int estimateTokens(String text) {
        return text == null ? 0 : Math.max(1, text.length() / 4);
    }

    private String truncate(String text, int maxLength) {
        if (text == null || text.length() <= maxLength) {
            return text;
        }
        return text.substring(0, maxLength);
    }
}
