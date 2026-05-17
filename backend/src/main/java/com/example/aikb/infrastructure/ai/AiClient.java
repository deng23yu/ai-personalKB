package com.example.aikb.infrastructure.ai;

import java.util.List;
import java.util.function.Consumer;

public interface AiClient {

    AiAnswer chat(String prompt, List<String> contexts);

    List<Double> embedding(String text);

    default AiAnswer chatStream(String prompt, List<String> contexts, Consumer<String> deltaConsumer) {
        AiAnswer answer = chat(prompt, contexts);
        String content = answer.getContent();
        if (content != null && deltaConsumer != null) {
            int size = 24;
            for (int start = 0; start < content.length(); start += size) {
                int end = Math.min(start + size, content.length());
                deltaConsumer.accept(content.substring(start, end));
            }
        }
        return answer;
    }
}
