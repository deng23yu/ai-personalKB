package com.example.aikb.doc.worker;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class TextChunkerTest {

    private final TextChunker chunker = new TextChunker();

    @Test
    void chunkShouldReturnEmptyListForBlankText() {
        assertThat(chunker.chunk("   ")).isEmpty();
    }

    @Test
    void chunkShouldSplitLongTextWithSequentialIndexesAndOverlap() {
        String text = "a".repeat(900);

        List<TextChunk> chunks = chunker.chunk(text);

        assertThat(chunks).hasSize(2);
        assertThat(chunks.get(0).getIndex()).isZero();
        assertThat(chunks.get(0).getContent()).hasSize(800);
        assertThat(chunks.get(1).getIndex()).isEqualTo(1);
        assertThat(chunks.get(1).getContent()).hasSize(220);
    }
}
