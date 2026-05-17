package com.example.aikb.admin.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.aikb.admin.api.dto.AdminAiLogQueryRequest;
import com.example.aikb.admin.api.dto.AdminAiLogResponse;
import com.example.aikb.admin.api.dto.AdminDocTaskQueryRequest;
import com.example.aikb.admin.api.dto.AdminDocTaskResponse;
import com.example.aikb.admin.api.dto.AdminDocumentQueryRequest;
import com.example.aikb.admin.api.dto.AdminDocumentResponse;
import com.example.aikb.admin.api.dto.AdminSearchIndexRebuildResponse;
import com.example.aikb.admin.api.dto.AdminSearchIndexResponse;
import com.example.aikb.admin.api.dto.AdminUsageQueryRequest;
import com.example.aikb.admin.api.dto.AdminUsageResponse;
import com.example.aikb.admin.api.dto.AdminUserQueryRequest;
import com.example.aikb.admin.api.dto.AdminUserResponse;
import com.example.aikb.admin.domain.AdminOperationLog;
import com.example.aikb.admin.domain.AiCallLog;
import com.example.aikb.admin.mapper.AdminOperationLogMapper;
import com.example.aikb.admin.mapper.AiCallLogMapper;
import com.example.aikb.admin.service.AdminService;
import com.example.aikb.common.api.PageResponse;
import com.example.aikb.common.exception.BusinessException;
import com.example.aikb.common.exception.ErrorCode;
import com.example.aikb.doc.domain.DocProcessTaskLog;
import com.example.aikb.doc.domain.DocumentStatus;
import com.example.aikb.doc.domain.KnowledgeDocument;
import com.example.aikb.doc.mapper.DocProcessTaskLogMapper;
import com.example.aikb.doc.mapper.KnowledgeDocumentMapper;
import com.example.aikb.doc.mq.DocumentProcessEvent;
import com.example.aikb.doc.mq.DocumentProcessProducer;
import com.example.aikb.infrastructure.search.ElasticsearchIndexManager;
import com.example.aikb.job.domain.UserDailyUsage;
import com.example.aikb.job.mapper.UserDailyUsageMapper;
import com.example.aikb.user.domain.SysUser;
import com.example.aikb.user.domain.UserStatus;
import com.example.aikb.user.mapper.SysUserMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class AdminServiceImpl implements AdminService {

    private final SysUserMapper userMapper;
    private final KnowledgeDocumentMapper documentMapper;
    private final DocProcessTaskLogMapper taskLogMapper;
    private final AiCallLogMapper aiCallLogMapper;
    private final UserDailyUsageMapper userDailyUsageMapper;
    private final AdminOperationLogMapper adminOperationLogMapper;
    private final DocumentProcessProducer documentProcessProducer;
    private final ElasticsearchIndexManager elasticsearchIndexManager;
    private final ObjectMapper objectMapper;

    public AdminServiceImpl(SysUserMapper userMapper,
            KnowledgeDocumentMapper documentMapper,
            DocProcessTaskLogMapper taskLogMapper,
            AiCallLogMapper aiCallLogMapper,
            UserDailyUsageMapper userDailyUsageMapper,
            AdminOperationLogMapper adminOperationLogMapper,
            DocumentProcessProducer documentProcessProducer,
            ElasticsearchIndexManager elasticsearchIndexManager,
            ObjectMapper objectMapper) {
        this.userMapper = userMapper;
        this.documentMapper = documentMapper;
        this.taskLogMapper = taskLogMapper;
        this.aiCallLogMapper = aiCallLogMapper;
        this.userDailyUsageMapper = userDailyUsageMapper;
        this.adminOperationLogMapper = adminOperationLogMapper;
        this.documentProcessProducer = documentProcessProducer;
        this.elasticsearchIndexManager = elasticsearchIndexManager;
        this.objectMapper = objectMapper;
    }

    @Override
    public PageResponse<AdminUserResponse> listUsers(AdminUserQueryRequest request) {
        String keyword = normalizeOptional(request.getKeyword());
        String status = normalizeOptionalUpper(request.getStatus());
        Page<SysUser> page = userMapper.selectPage(new Page<>(request.getPageNo(), request.getPageSize()),
                new LambdaQueryWrapper<SysUser>()
                        .and(StringUtils.hasText(keyword), wrapper -> wrapper
                                .like(SysUser::getUsername, keyword)
                                .or()
                                .like(SysUser::getEmail, keyword)
                                .or()
                                .like(SysUser::getNickname, keyword))
                        .eq(StringUtils.hasText(status), SysUser::getStatus, status)
                        .orderByDesc(SysUser::getCreatedAt));
        List<AdminUserResponse> items = page.getRecords().stream()
                .map(AdminUserResponse::from)
                .toList();
        return PageResponse.of(page.getCurrent(), page.getSize(), page.getTotal(), items);
    }

    @Override
    public PageResponse<AdminUsageResponse> listDailyUsages(AdminUsageQueryRequest request) {
        Page<UserDailyUsage> page = userDailyUsageMapper.selectPage(
                new Page<>(request.getPageNo(), request.getPageSize()),
                new LambdaQueryWrapper<UserDailyUsage>()
                        .eq(request.getUserId() != null, UserDailyUsage::getUserId, request.getUserId())
                        .eq(request.getStatDate() != null, UserDailyUsage::getStatDate, request.getStatDate())
                        .ge(request.getStartDate() != null, UserDailyUsage::getStatDate, request.getStartDate())
                        .le(request.getEndDate() != null, UserDailyUsage::getStatDate, request.getEndDate())
                        .orderByDesc(UserDailyUsage::getStatDate)
                        .orderByDesc(UserDailyUsage::getUpdatedAt));
        List<AdminUsageResponse> items = page.getRecords().stream()
                .map(AdminUsageResponse::from)
                .toList();
        return PageResponse.of(page.getCurrent(), page.getSize(), page.getTotal(), items);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean updateUserStatus(Long userId, String status) {
        String normalizedStatus = normalizeUserStatus(status);
        SysUser user = userMapper.selectById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "User not found");
        }
        userMapper.update(null, new LambdaUpdateWrapper<SysUser>()
                .eq(SysUser::getId, userId)
                .set(SysUser::getStatus, normalizedStatus)
                .set(SysUser::getUpdatedAt, LocalDateTime.now()));
        recordOperation("UPDATE_USER_STATUS", "USER", userId,
                Map.of("status", normalizedStatus, "username", user.getUsername()));
        return true;
    }

    @Override
    public PageResponse<AdminDocumentResponse> listDocuments(AdminDocumentQueryRequest request) {
        String status = normalizeOptionalUpper(request.getStatus());
        Page<KnowledgeDocument> page = documentMapper.selectPage(
                new Page<>(request.getPageNo(), request.getPageSize()),
                new LambdaQueryWrapper<KnowledgeDocument>()
                        .eq(request.getUserId() != null, KnowledgeDocument::getUserId, request.getUserId())
                        .eq(request.getKnowledgeBaseId() != null, KnowledgeDocument::getKnowledgeBaseId,
                                request.getKnowledgeBaseId())
                        .eq(StringUtils.hasText(status), KnowledgeDocument::getStatus, status)
                        .orderByDesc(KnowledgeDocument::getUpdatedAt));
        List<AdminDocumentResponse> items = page.getRecords().stream()
                .map(AdminDocumentResponse::from)
                .toList();
        return PageResponse.of(page.getCurrent(), page.getSize(), page.getTotal(), items);
    }

    @Override
    public PageResponse<AdminDocTaskResponse> listDocTasks(AdminDocTaskQueryRequest request) {
        String status = normalizeOptionalUpper(request.getStatus());
        Page<DocProcessTaskLog> page = taskLogMapper.selectPage(
                new Page<>(request.getPageNo(), request.getPageSize()),
                new LambdaQueryWrapper<DocProcessTaskLog>()
                        .eq(request.getUserId() != null, DocProcessTaskLog::getUserId, request.getUserId())
                        .eq(request.getKnowledgeBaseId() != null, DocProcessTaskLog::getKnowledgeBaseId,
                                request.getKnowledgeBaseId())
                        .eq(request.getDocumentId() != null, DocProcessTaskLog::getDocumentId,
                                request.getDocumentId())
                        .eq(StringUtils.hasText(status), DocProcessTaskLog::getStatus, status)
                        .orderByDesc(DocProcessTaskLog::getUpdatedAt));
        List<AdminDocTaskResponse> items = page.getRecords().stream()
                .map(AdminDocTaskResponse::from)
                .toList();
        return PageResponse.of(page.getCurrent(), page.getSize(), page.getTotal(), items);
    }

    @Override
    public PageResponse<AdminAiLogResponse> listAiLogs(AdminAiLogQueryRequest request) {
        Page<AiCallLog> page = aiCallLogMapper.selectPage(
                new Page<>(request.getPageNo(), request.getPageSize()),
                new LambdaQueryWrapper<AiCallLog>()
                        .eq(request.getUserId() != null, AiCallLog::getUserId, request.getUserId())
                        .eq(request.getKnowledgeBaseId() != null, AiCallLog::getKnowledgeBaseId,
                                request.getKnowledgeBaseId())
                        .eq(request.getSuccess() != null, AiCallLog::getSuccess,
                                request.getSuccess() != null && request.getSuccess() ? 1 : 0)
                        .orderByDesc(AiCallLog::getCreatedAt));
        List<AdminAiLogResponse> items = page.getRecords().stream()
                .map(AdminAiLogResponse::from)
                .toList();
        return PageResponse.of(page.getCurrent(), page.getSize(), page.getTotal(), items);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean retryDocument(Long documentId) {
        KnowledgeDocument document = documentMapper.selectById(documentId);
        if (document == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "Document not found");
        }
        if (!DocumentStatus.FAILED.equals(document.getStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "Only failed documents can be retried");
        }

        documentMapper.update(null, new LambdaUpdateWrapper<KnowledgeDocument>()
                .eq(KnowledgeDocument::getId, documentId)
                .set(KnowledgeDocument::getStatus, DocumentStatus.UPLOADED)
                .setSql("retry_count = retry_count + 1")
                .set(KnowledgeDocument::getLastError, null)
                .set(KnowledgeDocument::getUpdatedAt, LocalDateTime.now()));
        documentProcessProducer.sendRebuild(buildProcessEvent(document));
        recordOperation("RETRY_DOCUMENT", "DOCUMENT", documentId,
                Map.of("userId", document.getUserId(), "knowledgeBaseId", document.getKnowledgeBaseId()));
        return true;
    }

    @Override
    public AdminSearchIndexResponse searchIndexStatus() {
        try {
            return AdminSearchIndexResponse.from(elasticsearchIndexManager.status());
        } catch (Exception ex) {
            throw new BusinessException(ErrorCode.SEARCH_UNAVAILABLE, "Search index status unavailable");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AdminSearchIndexRebuildResponse rebuildSearchIndex() {
        ElasticsearchIndexManager.IndexStatus status;
        try {
            status = elasticsearchIndexManager.recreateIndex();
        } catch (Exception ex) {
            throw new BusinessException(ErrorCode.SEARCH_UNAVAILABLE, "Search index rebuild failed");
        }

        List<KnowledgeDocument> documents = documentMapper.selectList(new LambdaQueryWrapper<KnowledgeDocument>()
                .eq(KnowledgeDocument::getStatus, DocumentStatus.INDEXED)
                .orderByAsc(KnowledgeDocument::getId));
        LocalDateTime now = LocalDateTime.now();
        for (KnowledgeDocument document : documents) {
            documentMapper.update(null, new LambdaUpdateWrapper<KnowledgeDocument>()
                    .eq(KnowledgeDocument::getId, document.getId())
                    .set(KnowledgeDocument::getStatus, DocumentStatus.UPLOADED)
                    .set(KnowledgeDocument::getChunkCount, 0)
                    .set(KnowledgeDocument::getLastError, null)
                    .set(KnowledgeDocument::getIndexedAt, null)
                    .set(KnowledgeDocument::getUpdatedAt, now));
            documentProcessProducer.sendRebuild(buildProcessEvent(document));
        }
        recordOperation("REBUILD_SEARCH_INDEX", "SEARCH_INDEX", null,
                Map.of("indexName", status.getIndexName(),
                        "vectorDimensions", status.getConfiguredVectorDimensions(),
                        "submittedDocuments", documents.size()));
        return new AdminSearchIndexRebuildResponse(
                status.getIndexName(),
                status.getConfiguredVectorDimensions(),
                documents.size());
    }

    private DocumentProcessEvent buildProcessEvent(KnowledgeDocument document) {
        DocumentProcessEvent event = new DocumentProcessEvent();
        event.setEventId(UUID.randomUUID().toString());
        event.setUserId(document.getUserId());
        event.setKnowledgeBaseId(document.getKnowledgeBaseId());
        event.setDocumentId(document.getId());
        event.setStorageKey(document.getStorageKey());
        event.setFilename(document.getFilename());
        event.setFileExt(document.getFileExt());
        event.setContentHash(document.getContentHash());
        event.setOccurredAt(LocalDateTime.now());
        return event;
    }

    private void recordOperation(String operationType, String targetType, Long targetId, Map<String, Object> detail) {
        AdminOperationLog log = new AdminOperationLog();
        log.setAdminUserId(StpUtil.getLoginIdAsLong());
        log.setOperationType(operationType);
        log.setTargetType(targetType);
        log.setTargetId(targetId);
        log.setDetailJson(toJson(detail));
        log.setCreatedAt(LocalDateTime.now());
        adminOperationLogMapper.insert(log);
    }

    private String toJson(Map<String, Object> detail) {
        try {
            return objectMapper.writeValueAsString(new LinkedHashMap<>(detail));
        } catch (JsonProcessingException ex) {
            return "{}";
        }
    }

    private String normalizeUserStatus(String status) {
        String normalized = normalizeOptionalUpper(status);
        if (!UserStatus.NORMAL.equals(normalized) && !UserStatus.DISABLED.equals(normalized)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "Invalid user status");
        }
        return normalized;
    }

    private String normalizeOptionalUpper(String value) {
        String normalized = normalizeOptional(value);
        return normalized == null ? null : normalized.toUpperCase(Locale.ROOT);
    }

    private String normalizeOptional(String value) {
        String normalized = value == null ? null : value.trim();
        return StringUtils.hasText(normalized) ? normalized : null;
    }
}
