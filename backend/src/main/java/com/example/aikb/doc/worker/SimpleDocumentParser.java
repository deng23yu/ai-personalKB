package com.example.aikb.doc.worker;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Locale;
import org.apache.pdfbox.Loader;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.commonmark.node.Node;
import org.commonmark.parser.Parser;
import org.commonmark.renderer.text.TextContentRenderer;
import org.springframework.stereotype.Component;

@Component
public class SimpleDocumentParser implements DocumentParser {

    private final Parser markdownParser = Parser.builder().build();
    private final TextContentRenderer markdownRenderer = TextContentRenderer.builder().build();

    @Override
    public boolean supports(String fileExt) {
        String normalized = normalize(fileExt);
        return "pdf".equals(normalized)
                || "txt".equals(normalized)
                || "md".equals(normalized)
                || "markdown".equals(normalized);
    }

    @Override
    public ParsedDocument parse(String fileExt, InputStream inputStream) throws IOException {
        String normalized = normalize(fileExt);
        if ("pdf".equals(normalized)) {
            return new ParsedDocument(parsePdf(inputStream));
        }
        String text = new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
        if ("md".equals(normalized) || "markdown".equals(normalized)) {
            Node document = markdownParser.parse(text);
            text = markdownRenderer.render(document);
        }
        return new ParsedDocument(text);
    }

    private String parsePdf(InputStream inputStream) throws IOException {
        try (PDDocument document = Loader.loadPDF(inputStream.readAllBytes())) {
            return new PDFTextStripper().getText(document);
        }
    }

    private String normalize(String fileExt) {
        return fileExt == null ? "" : fileExt.trim().toLowerCase(Locale.ROOT);
    }
}
