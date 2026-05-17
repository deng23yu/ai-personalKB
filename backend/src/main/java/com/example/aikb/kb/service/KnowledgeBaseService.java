package com.example.aikb.kb.service;

import com.example.aikb.common.api.PageResponse;
import com.example.aikb.kb.api.dto.KnowledgeBaseCreateRequest;
import com.example.aikb.kb.api.dto.KnowledgeBaseQueryRequest;
import com.example.aikb.kb.api.dto.KnowledgeBaseResponse;
import com.example.aikb.kb.api.dto.KnowledgeBaseUpdateRequest;

public interface KnowledgeBaseService {

    KnowledgeBaseResponse create(KnowledgeBaseCreateRequest request);

    PageResponse<KnowledgeBaseResponse> listMine(KnowledgeBaseQueryRequest request);

    KnowledgeBaseResponse detail(Long kbId);

    KnowledgeBaseResponse update(Long kbId, KnowledgeBaseUpdateRequest request);

    boolean delete(Long kbId);
}
