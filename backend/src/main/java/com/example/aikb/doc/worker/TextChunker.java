package com.example.aikb.doc.worker;

import java.util.ArrayList;
import java.util.List;
import org.springframework.stereotype.Component;

@Component
public class TextChunker {

    private static final int CHUNK_SIZE = 800;
    private static final int OVERLAP_SIZE = 120;

    public List<TextChunk> chunk(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        List<TextChunk> chunks = new ArrayList<>();
        int start = 0;
        int index = 0;
        while (start < text.length()) {
            int end = Math.min(start + CHUNK_SIZE, text.length());
            String content = text.substring(start, end).trim();
            if (!content.isBlank()) {
                chunks.add(new TextChunk(index++, content));
            }
            if (end == text.length()) {
                break;
            }
            start = Math.max(0, end - OVERLAP_SIZE);
        }
        return chunks;
    }
}
