package com.example.aikb.doc.api;

import com.example.aikb.common.api.ApiResponse;
import com.example.aikb.common.api.PageResponse;
import com.example.aikb.doc.api.dto.DocumentQueryRequest;
import com.example.aikb.doc.api.dto.DocumentResponse;
import com.example.aikb.doc.api.dto.DocumentRetryResponse;
import com.example.aikb.doc.api.dto.DocumentUploadResponse;
import com.example.aikb.doc.service.DocumentService;
import jakarta.validation.Valid;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@Validated
@RestController
@RequestMapping("/api/kbs/{kbId}/documents")
public class DocumentController {

    private final DocumentService documentService;

    public DocumentController(DocumentService documentService) {
        this.documentService = documentService;
    }

    @PostMapping
    public ApiResponse<DocumentUploadResponse> upload(
            @PathVariable Long kbId,
            @RequestParam("file") MultipartFile file) {
        return ApiResponse.success(documentService.upload(kbId, file));
    }

    @GetMapping
    public ApiResponse<PageResponse<DocumentResponse>> list(
            @PathVariable Long kbId,
            @Valid @ModelAttribute DocumentQueryRequest request) {
        return ApiResponse.success(documentService.list(kbId, request));
    }

    @GetMapping("/{documentId}")
    public ApiResponse<DocumentResponse> detail(@PathVariable Long kbId, @PathVariable Long documentId) {
        return ApiResponse.success(documentService.detail(kbId, documentId));
    }

    @DeleteMapping("/{documentId}")
    public ApiResponse<Boolean> delete(@PathVariable Long kbId, @PathVariable Long documentId) {
        return ApiResponse.success(documentService.delete(kbId, documentId));
    }

    @PostMapping("/{documentId}/retry")
    public ApiResponse<DocumentRetryResponse> retry(@PathVariable Long kbId, @PathVariable Long documentId) {
        return ApiResponse.success(documentService.retry(kbId, documentId));
    }
}
