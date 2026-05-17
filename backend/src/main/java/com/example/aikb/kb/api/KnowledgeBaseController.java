package com.example.aikb.kb.api;

import com.example.aikb.common.api.ApiResponse;
import com.example.aikb.common.api.PageResponse;
import com.example.aikb.kb.api.dto.KnowledgeBaseCreateRequest;
import com.example.aikb.kb.api.dto.KnowledgeBaseQueryRequest;
import com.example.aikb.kb.api.dto.KnowledgeBaseResponse;
import com.example.aikb.kb.api.dto.KnowledgeBaseUpdateRequest;
import com.example.aikb.kb.service.KnowledgeBaseService;
import jakarta.validation.Valid;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/kbs")
public class KnowledgeBaseController {

    private final KnowledgeBaseService knowledgeBaseService;

    public KnowledgeBaseController(KnowledgeBaseService knowledgeBaseService) {
        this.knowledgeBaseService = knowledgeBaseService;
    }

    @PostMapping
    public ApiResponse<KnowledgeBaseResponse> create(@Valid @RequestBody KnowledgeBaseCreateRequest request) {
        return ApiResponse.success(knowledgeBaseService.create(request));
    }

    @GetMapping
    public ApiResponse<PageResponse<KnowledgeBaseResponse>> listMine(
            @Valid @ModelAttribute KnowledgeBaseQueryRequest request) {
        return ApiResponse.success(knowledgeBaseService.listMine(request));
    }

    @GetMapping("/{kbId}")
    public ApiResponse<KnowledgeBaseResponse> detail(@PathVariable Long kbId) {
        return ApiResponse.success(knowledgeBaseService.detail(kbId));
    }

    @PutMapping("/{kbId}")
    public ApiResponse<KnowledgeBaseResponse> update(
            @PathVariable Long kbId,
            @Valid @RequestBody KnowledgeBaseUpdateRequest request) {
        return ApiResponse.success(knowledgeBaseService.update(kbId, request));
    }

    @DeleteMapping("/{kbId}")
    public ApiResponse<Boolean> delete(@PathVariable Long kbId) {
        return ApiResponse.success(knowledgeBaseService.delete(kbId));
    }
}
