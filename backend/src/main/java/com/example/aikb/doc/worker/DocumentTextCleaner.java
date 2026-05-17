package com.example.aikb.doc.worker;

import org.springframework.stereotype.Component;

@Component
public class DocumentTextCleaner {

    public String clean(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("\u0000", " ")
                .replaceAll("[\\t\\x0B\\f\\r]+", " ")
                .replaceAll(" {2,}", " ")
                .replaceAll("\\n{3,}", "\n\n")
                .trim();
    }
}
