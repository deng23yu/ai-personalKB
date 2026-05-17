package com.example.aikb.doc.service;

import com.example.aikb.common.api.PageResponse;
import com.example.aikb.doc.api.dto.DocumentQueryRequest;
import com.example.aikb.doc.api.dto.DocumentResponse;
import com.example.aikb.doc.api.dto.DocumentRetryResponse;
import com.example.aikb.doc.api.dto.DocumentUploadResponse;
import org.springframework.web.multipart.MultipartFile;

public interface DocumentService {

    DocumentUploadResponse upload(Long kbId, MultipartFile file);

    PageResponse<DocumentResponse> list(Long kbId, DocumentQueryRequest request);

    DocumentResponse detail(Long kbId, Long documentId);

    boolean delete(Long kbId, Long documentId);

    DocumentRetryResponse retry(Long kbId, Long documentId);
}
