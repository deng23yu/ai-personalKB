package com.example.aikb.doc.worker;

import java.util.List;

public interface EmbeddingService {

    List<Double> embed(String text);
}
