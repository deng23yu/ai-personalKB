package com.example.aikb.infrastructure.ai;

import static org.assertj.core.api.Assertions.assertThat;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.ArrayList;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class OpenAiCompatibleAiClientTest {

    private HttpServer server;
    private OpenAiCompatibleAiClient client;
    private volatile String chatRequestBody;
    private volatile String embeddingRequestBody;
    private volatile String authorizationHeader;

    @BeforeEach
    void setUp() throws IOException {
        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/v1/chat/completions", this::handleChat);
        server.createContext("/v1/embeddings", this::handleEmbedding);
        server.setExecutor(Executors.newSingleThreadExecutor());
        server.start();

        AiProviderProperties properties = new AiProviderProperties();
        properties.setBaseUrl("http://127.0.0.1:" + server.getAddress().getPort() + "/v1");
        properties.setApiKey("test-key");
        properties.setModel("chat-model");
        properties.setEmbeddingModel("embedding-model");
        properties.setTimeoutSeconds(5);
        client = new OpenAiCompatibleAiClient(properties, new ObjectMapper());
    }

    @AfterEach
    void tearDown() {
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    void chatShouldCallOpenAiCompatibleChatEndpoint() {
        AiAnswer answer = client.chat("What is RAG?", List.of("RAG means retrieval augmented generation."));

        assertThat(answer.getContent()).isEqualTo("RAG is retrieval augmented generation.");
        assertThat(answer.getPromptTokens()).isEqualTo(11);
        assertThat(answer.getCompletionTokens()).isEqualTo(7);
        assertThat(answer.getTotalTokens()).isEqualTo(18);
        assertThat(chatRequestBody).contains("\"model\":\"chat-model\"");
        assertThat(chatRequestBody).contains("RAG means retrieval augmented generation.");
        assertThat(authorizationHeader).isEqualTo("Bearer test-key");
    }

    @Test
    void chatStreamShouldParseOpenAiCompatibleSseDeltas() {
        List<String> deltas = new ArrayList<>();

        AiAnswer answer = client.chatStream("What is RAG?", List.of("context"), deltas::add);

        assertThat(answer.getContent()).isEqualTo("Hello stream");
        assertThat(deltas).containsExactly("Hello ", "stream");
        assertThat(answer.getPromptTokens()).isEqualTo(5);
        assertThat(answer.getCompletionTokens()).isEqualTo(2);
        assertThat(answer.getTotalTokens()).isEqualTo(7);
        assertThat(chatRequestBody).contains("\"stream\":true");
    }

    @Test
    void embeddingShouldCallOpenAiCompatibleEmbeddingEndpoint() {
        List<Double> vector = client.embedding("hello");

        assertThat(vector).containsExactly(0.1d, 0.2d, 0.3d);
        assertThat(embeddingRequestBody).contains("\"model\":\"embedding-model\"");
        assertThat(embeddingRequestBody).contains("\"input\":\"hello\"");
        assertThat(authorizationHeader).isEqualTo("Bearer test-key");
    }

    private void handleChat(HttpExchange exchange) throws IOException {
        authorizationHeader = exchange.getRequestHeaders().getFirst("Authorization");
        chatRequestBody = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        if (chatRequestBody.contains("\"stream\":true")) {
            writeSse(exchange, """
                    data: {"choices":[{"delta":{"content":"Hello "}}]}

                    data: {"choices":[{"delta":{"content":"stream"}}]}

                    data: {"choices":[],"usage":{"prompt_tokens":5,"completion_tokens":2,"total_tokens":7}}

                    data: [DONE]

                    """);
            return;
        }
        writeJson(exchange, """
                {
                  "choices": [
                    {
                      "message": {
                        "content": "RAG is retrieval augmented generation."
                      }
                    }
                  ],
                  "usage": {
                    "prompt_tokens": 11,
                    "completion_tokens": 7,
                    "total_tokens": 18
                  }
                }
                """);
    }

    private void handleEmbedding(HttpExchange exchange) throws IOException {
        authorizationHeader = exchange.getRequestHeaders().getFirst("Authorization");
        embeddingRequestBody = new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
        writeJson(exchange, """
                {
                  "data": [
                    {
                      "embedding": [0.1, 0.2, 0.3]
                    }
                  ]
                }
                """);
    }

    private void writeJson(HttpExchange exchange, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "application/json");
        exchange.sendResponseHeaders(200, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }

    private void writeSse(HttpExchange exchange, String body) throws IOException {
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().add("Content-Type", "text/event-stream");
        exchange.sendResponseHeaders(200, bytes.length);
        exchange.getResponseBody().write(bytes);
        exchange.close();
    }
}
