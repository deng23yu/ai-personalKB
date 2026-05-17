package com.example.aikb.doc.worker;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;

class DocumentTextCleanerTest {

    private final DocumentTextCleaner cleaner = new DocumentTextCleaner();

    @Test
    void cleanShouldNormalizeControlCharsAndSpaces() {
        String text = " hello\u0000\t world  \r\n\n\n\nnext ";

        String cleaned = cleaner.clean(text);

        assertThat(cleaned).isEqualTo("hello world \n\nnext");
    }

    @Test
    void cleanShouldReturnEmptyStringWhenTextIsNull() {
        assertThat(cleaner.clean(null)).isEmpty();
    }
}
