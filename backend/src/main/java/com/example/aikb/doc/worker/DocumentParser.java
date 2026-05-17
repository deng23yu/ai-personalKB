package com.example.aikb.doc.worker;

import java.io.IOException;
import java.io.InputStream;

public interface DocumentParser {

    boolean supports(String fileExt);

    ParsedDocument parse(String fileExt, InputStream inputStream) throws IOException;
}
