package com.example.aikb.doc.worker;

public class TextChunk {

    private final int index;
    private final String content;

    public TextChunk(int index, String content) {
        this.index = index;
        this.content = content;
    }

    public int getIndex() {
        return index;
    }

    public String getContent() {
        return content;
    }
}
