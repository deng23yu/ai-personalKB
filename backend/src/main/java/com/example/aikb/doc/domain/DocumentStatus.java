package com.example.aikb.doc.domain;

import java.util.Set;

public final class DocumentStatus {

    public static final String UPLOADED = "UPLOADED";
    public static final String PARSING = "PARSING";
    public static final String PARSED = "PARSED";
    public static final String CHUNKING = "CHUNKING";
    public static final String EMBEDDING = "EMBEDDING";
    public static final String INDEXED = "INDEXED";
    public static final String FAILED = "FAILED";

    private static final Set<String> ALL = Set.of(
            UPLOADED,
            PARSING,
            PARSED,
            CHUNKING,
            EMBEDDING,
            INDEXED,
            FAILED
    );

    private DocumentStatus() {
    }

    public static boolean isValid(String status) {
        return status != null && ALL.contains(status);
    }
}
