package com.example.aikb.doc.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.aikb.common.api.PageResponse;
import com.example.aikb.common.exception.BusinessException;
import com.example.aikb.common.exception.ErrorCode;
import com.example.aikb.doc.api.dto.DocumentQueryRequest;
import com.example.aikb.doc.api.dto.DocumentResponse;
import com.example.aikb.doc.api.dto.DocumentRetryResponse;
import com.example.aikb.doc.api.dto.DocumentUploadResponse;
import com.example.aikb.doc.domain.DocumentStatus;
import com.example.aikb.doc.domain.KnowledgeDocument;
import com.example.aikb.doc.mapper.KnowledgeDocumentMapper;
import com.example.aikb.doc.mq.DocumentProcessEvent;
import com.example.aikb.doc.mq.DocumentProcessProducer;
import com.example.aikb.doc.service.DocumentService;
import com.example.aikb.infrastructure.redis.RedisKey;
import com.example.aikb.infrastructure.storage.FileStorageService;
import com.example.aikb.kb.domain.KnowledgeBase;
import com.example.aikb.kb.domain.KnowledgeBaseStatus;
import com.example.aikb.kb.mapper.KnowledgeBaseMapper;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.security.DigestInputStream;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HexFormat;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

@Service
public class DocumentServiceImpl implements DocumentService {

    private static final long MAX_FILE_SIZE = 20L * 1024 * 1024;
    private static final Set<String> ALLOWED_EXTENSIONS = Set.of("pdf", "txt", "md", "markdown");
    private static final DateTimeFormatter STORAGE_DATE_FORMAT = DateTimeFormatter.ofPattern("yyyy/MM/dd");

    @Value("${app.upload.daily-limit:20}")
    private int uploadDailyLimit;

    private final KnowledgeDocumentMapper documentMapper;
    private final KnowledgeBaseMapper knowledgeBaseMapper;
    private final FileStorageService fileStorageService;
    private final DocumentProcessProducer documentProcessProducer;
    private final StringRedisTemplate stringRedisTemplate;

    public DocumentServiceImpl(KnowledgeDocumentMapper documentMapper,
            KnowledgeBaseMapper knowledgeBaseMapper,
            FileStorageService fileStorageService,
            DocumentProcessProducer documentProcessProducer,
            StringRedisTemplate stringRedisTemplate) {
        this.documentMapper = documentMapper;
        this.knowledgeBaseMapper = knowledgeBaseMapper;
        this.fileStorageService = fileStorageService;
        this.documentProcessProducer = documentProcessProducer;
        this.stringRedisTemplate = stringRedisTemplate;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DocumentUploadResponse upload(Long kbId, MultipartFile file) {
        Long userId = currentUserId();
        requireOwnedKnowledgeBase(userId, kbId);
        validateFile(file);
        enforceUploadLimit(userId);

        String filename = normalizeFilename(file.getOriginalFilename());
        String fileExt = extractExtension(filename);
        String storageKey = buildStorageKey(userId, kbId, fileExt);
        String contentHash = sha256(file);
        LocalDateTime now = LocalDateTime.now();

        try {
            fileStorageService.save(storageKey, file.getInputStream());
        } catch (IOException ex) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "File save failed");
        }

        KnowledgeDocument document = new KnowledgeDocument();
        document.setUserId(userId);
        document.setKnowledgeBaseId(kbId);
        document.setFilename(filename);
        document.setFileExt(fileExt);
        document.setMimeType(normalizeMimeType(file.getContentType()));
        document.setFileSize(file.getSize());
        document.setStorageKey(storageKey);
        document.setContentHash(contentHash);
        document.setStatus(DocumentStatus.UPLOADED);
        document.setChunkCount(0);
        document.setRetryCount(0);
        document.setCreatedAt(now);
        document.setUpdatedAt(now);
        document.setDeleted(0);

        try {
            documentMapper.insert(document);
            incrementDocumentCount(kbId, 1);
            documentProcessProducer.sendUploaded(buildProcessEvent(document));
        } catch (RuntimeException ex) {
            deleteStoredFileQuietly(storageKey);
            throw ex;
        }

        return new DocumentUploadResponse(
                document.getId(),
                document.getFilename(),
                document.getFileExt(),
                document.getFileSize(),
                document.getStatus(),
                "Document uploaded and submitted for processing"
        );
    }

    @Override
    public PageResponse<DocumentResponse> list(Long kbId, DocumentQueryRequest request) {
        Long userId = currentUserId();
        requireOwnedKnowledgeBase(userId, kbId);
        String status = normalizeStatus(request.getStatus(), false);

        LambdaQueryWrapper<KnowledgeDocument> wrapper = new LambdaQueryWrapper<KnowledgeDocument>()
                .eq(KnowledgeDocument::getUserId, userId)
                .eq(KnowledgeDocument::getKnowledgeBaseId, kbId)
                .eq(StringUtils.hasText(status), KnowledgeDocument::getStatus, status)
                .orderByDesc(KnowledgeDocument::getCreatedAt);

        Page<KnowledgeDocument> page = documentMapper.selectPage(
                new Page<>(request.getPageNo(), request.getPageSize()),
                wrapper
        );
        List<DocumentResponse> items = page.getRecords().stream()
                .map(DocumentResponse::from)
                .toList();
        return PageResponse.of(page.getCurrent(), page.getSize(), page.getTotal(), items);
    }

    @Override
    public DocumentResponse detail(Long kbId, Long documentId) {
        return DocumentResponse.from(requireOwnedDocument(kbId, documentId));
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean delete(Long kbId, Long documentId) {
        KnowledgeDocument document = requireOwnedDocument(kbId, documentId);
        int updated = documentMapper.update(null, new LambdaUpdateWrapper<KnowledgeDocument>()
                .eq(KnowledgeDocument::getId, documentId)
                .eq(KnowledgeDocument::getUserId, document.getUserId())
                .eq(KnowledgeDocument::getKnowledgeBaseId, kbId)
                .set(KnowledgeDocument::getDeleted, 1)
                .set(KnowledgeDocument::getUpdatedAt, LocalDateTime.now()));
        if (updated == 0) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "Document not found");
        }
        incrementDocumentCount(kbId, -1);
        deleteStoredFileQuietly(document.getStorageKey());
        return true;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public DocumentRetryResponse retry(Long kbId, Long documentId) {
        KnowledgeDocument document = requireOwnedDocument(kbId, documentId);
        if (!DocumentStatus.FAILED.equals(document.getStatus())) {
            throw new BusinessException(ErrorCode.CONFLICT, "Only failed documents can be retried");
        }

        document.setStatus(DocumentStatus.UPLOADED);
        document.setRetryCount(document.getRetryCount() == null ? 1 : document.getRetryCount() + 1);
        document.setLastError(null);
        document.setUpdatedAt(LocalDateTime.now());
        documentMapper.updateById(document);
        documentProcessProducer.sendRebuild(buildProcessEvent(document));

        return new DocumentRetryResponse(document.getId(), document.getStatus(), "Document retry task submitted");
    }

    private KnowledgeDocument requireOwnedDocument(Long kbId, Long documentId) {
        Long userId = currentUserId();
        requireOwnedKnowledgeBase(userId, kbId);
        KnowledgeDocument document = documentMapper.selectOne(new LambdaQueryWrapper<KnowledgeDocument>()
                .eq(KnowledgeDocument::getId, documentId)
                .eq(KnowledgeDocument::getUserId, userId)
                .eq(KnowledgeDocument::getKnowledgeBaseId, kbId)
                .last("LIMIT 1"));
        if (document == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "Document not found");
        }
        return document;
    }

    private KnowledgeBase requireOwnedKnowledgeBase(Long userId, Long kbId) {
        KnowledgeBase knowledgeBase = knowledgeBaseMapper.selectOne(new LambdaQueryWrapper<KnowledgeBase>()
                .eq(KnowledgeBase::getId, kbId)
                .eq(KnowledgeBase::getUserId, userId)
                .eq(KnowledgeBase::getStatus, KnowledgeBaseStatus.NORMAL)
                .last("LIMIT 1"));
        if (knowledgeBase == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "Knowledge base not found");
        }
        return knowledgeBase;
    }

    private void incrementDocumentCount(Long kbId, int delta) {
        String expression = delta > 0 ? "document_count + " + delta : "GREATEST(document_count - 1, 0)";
        knowledgeBaseMapper.update(null, new LambdaUpdateWrapper<KnowledgeBase>()
                .eq(KnowledgeBase::getId, kbId)
                .setSql("document_count = " + expression)
                .set(KnowledgeBase::getUpdatedAt, LocalDateTime.now()));
    }

    private void validateFile(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "File is required");
        }
        if (file.getSize() > MAX_FILE_SIZE) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "File size exceeds 20MB");
        }
        String filename = normalizeFilename(file.getOriginalFilename());
        String fileExt = extractExtension(filename);
        if (!ALLOWED_EXTENSIONS.contains(fileExt)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "Only PDF, TXT and Markdown files are supported");
        }
    }

    private void enforceUploadLimit(Long userId) {
        long count = incrementWithTtl(RedisKey.uploadDayLimit(userId, LocalDate.now()), Duration.ofDays(2));
        if (count > uploadDailyLimit) {
            throw new BusinessException(ErrorCode.TOO_MANY_REQUESTS, "Upload daily limit exceeded");
        }
    }

    private long incrementWithTtl(String key, Duration ttl) {
        Long count = stringRedisTemplate.opsForValue().increment(key);
        if (count != null && count == 1L) {
            stringRedisTemplate.expire(key, ttl);
        }
        return count == null ? 0L : count;
    }

    private String normalizeFilename(String originalFilename) {
        String filename = originalFilename == null ? null : originalFilename.trim();
        if (!StringUtils.hasText(filename)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "Filename is required");
        }
        filename = filename.replace("\\", "/");
        int lastSlash = filename.lastIndexOf('/');
        return lastSlash >= 0 ? filename.substring(lastSlash + 1) : filename;
    }

    private String extractExtension(String filename) {
        int dotIndex = filename.lastIndexOf('.');
        if (dotIndex < 0 || dotIndex == filename.length() - 1) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "File extension is required");
        }
        return filename.substring(dotIndex + 1).toLowerCase(Locale.ROOT);
    }

    private String normalizeMimeType(String mimeType) {
        String normalized = mimeType == null ? null : mimeType.trim();
        return StringUtils.hasText(normalized) ? normalized : null;
    }

    private String normalizeStatus(String status, boolean required) {
        String normalized = status == null ? null : status.trim().toUpperCase(Locale.ROOT);
        if (!StringUtils.hasText(normalized)) {
            if (required) {
                throw new BusinessException(ErrorCode.BAD_REQUEST);
            }
            return null;
        }
        if (!DocumentStatus.isValid(normalized)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "Invalid document status");
        }
        return normalized;
    }

    private String buildStorageKey(Long userId, Long kbId, String fileExt) {
        String datePath = LocalDateTime.now().format(STORAGE_DATE_FORMAT);
        return "documents/%d/%d/%s/%s.%s".formatted(userId, kbId, datePath, UUID.randomUUID(), fileExt);
    }

    private String sha256(MultipartFile file) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            try (InputStream inputStream = file.getInputStream();
                    DigestInputStream digestInputStream = new DigestInputStream(inputStream, digest)) {
                digestInputStream.transferTo(OutputStream.nullOutputStream());
            }
            return HexFormat.of().formatHex(digest.digest());
        } catch (IOException | NoSuchAlgorithmException ex) {
            throw new BusinessException(ErrorCode.INTERNAL_ERROR, "File hash calculation failed");
        }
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

    private void deleteStoredFileQuietly(String storageKey) {
        try {
            fileStorageService.delete(storageKey);
        } catch (IOException ignored) {
        }
    }

    private Long currentUserId() {
        return StpUtil.getLoginIdAsLong();
    }
}
