package com.example.aikb.doc.worker;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.example.aikb.doc.domain.DocProcessTaskLog;
import com.example.aikb.doc.domain.DocProcessTaskStatus;
import com.example.aikb.doc.domain.DocumentChunk;
import com.example.aikb.doc.domain.DocumentChunkStatus;
import com.example.aikb.doc.domain.DocumentStatus;
import com.example.aikb.doc.domain.KnowledgeDocument;
import com.example.aikb.doc.mapper.DocProcessTaskLogMapper;
import com.example.aikb.doc.mapper.DocumentChunkMapper;
import com.example.aikb.doc.mapper.KnowledgeDocumentMapper;
import com.example.aikb.doc.mq.DocumentProcessEvent;
import com.example.aikb.infrastructure.redis.RedisKey;
import com.example.aikb.infrastructure.storage.FileStorageService;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.List;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

@Service
public class DocProcessServiceImpl implements DocProcessService {

    private static final Logger log = LoggerFactory.getLogger(DocProcessServiceImpl.class);
    private static final Duration DOCUMENT_LOCK_TTL = Duration.ofMinutes(10);
    private static final int ERROR_MESSAGE_MAX_LENGTH = 1000;

    private final KnowledgeDocumentMapper documentMapper;
    private final DocumentChunkMapper chunkMapper;
    private final DocProcessTaskLogMapper taskLogMapper;
    private final FileStorageService fileStorageService;
    private final DocumentParser documentParser;
    private final DocumentTextCleaner textCleaner;
    private final TextChunker textChunker;
    private final EmbeddingService embeddingService;
    private final DocumentChunkIndexer documentChunkIndexer;
    private final StringRedisTemplate stringRedisTemplate;

    public DocProcessServiceImpl(KnowledgeDocumentMapper documentMapper,
            DocumentChunkMapper chunkMapper,
            DocProcessTaskLogMapper taskLogMapper,
            FileStorageService fileStorageService,
            DocumentParser documentParser,
            DocumentTextCleaner textCleaner,
            TextChunker textChunker,
            EmbeddingService embeddingService,
            DocumentChunkIndexer documentChunkIndexer,
            StringRedisTemplate stringRedisTemplate) {
        this.documentMapper = documentMapper;
        this.chunkMapper = chunkMapper;
        this.taskLogMapper = taskLogMapper;
        this.fileStorageService = fileStorageService;
        this.documentParser = documentParser;
        this.textCleaner = textCleaner;
        this.textChunker = textChunker;
        this.embeddingService = embeddingService;
        this.documentChunkIndexer = documentChunkIndexer;
        this.stringRedisTemplate = stringRedisTemplate;
    }

    @Override
    public void process(DocumentProcessEvent event, String taskType) {
        if (event == null || event.getDocumentId() == null || !StringUtils.hasText(event.getEventId())) {
            log.warn("Skip invalid document process event: {}", event);
            return;
        }
        DocProcessTaskLog taskLog = createTaskLog(event, taskType);
        if (taskLog == null) {
            log.info("Skip duplicated document process event, eventId={}", event.getEventId());
            return;
        }

        String lockKey = RedisKey.documentLock(event.getDocumentId());
        Boolean locked = stringRedisTemplate.opsForValue()
                .setIfAbsent(lockKey, event.getEventId(), DOCUMENT_LOCK_TTL);
        if (!Boolean.TRUE.equals(locked)) {
            finishTask(taskLog.getId(), DocProcessTaskStatus.SKIPPED, "Document is being processed");
            return;
        }

        try {
            processInternal(event, taskLog);
        } catch (Exception ex) {
            String message = truncate(ex.getMessage());
            markDocumentFailed(event.getDocumentId(), message);
            finishTask(taskLog.getId(), DocProcessTaskStatus.FAILED, message);
            log.error("Document process failed, eventId={}, documentId={}",
                    event.getEventId(), event.getDocumentId(), ex);
        } finally {
            releaseLock(lockKey, event.getEventId());
        }
    }

    private void processInternal(DocumentProcessEvent event, DocProcessTaskLog taskLog) throws Exception {
        KnowledgeDocument document = documentMapper.selectOne(new LambdaQueryWrapper<KnowledgeDocument>()
                .eq(KnowledgeDocument::getId, event.getDocumentId())
                .eq(KnowledgeDocument::getUserId, event.getUserId())
                .eq(KnowledgeDocument::getKnowledgeBaseId, event.getKnowledgeBaseId())
                .last("LIMIT 1"));
        if (document == null) {
            finishTask(taskLog.getId(), DocProcessTaskStatus.SKIPPED, "Document not found");
            return;
        }
        if (DocumentStatus.INDEXED.equals(document.getStatus())) {
            finishTask(taskLog.getId(), DocProcessTaskStatus.SUCCESS, null);
            return;
        }
        if (!documentParser.supports(document.getFileExt())) {
            throw new IllegalArgumentException("Unsupported document type: " + document.getFileExt());
        }

        updateDocumentStatus(document.getId(), DocumentStatus.PARSING);
        ParsedDocument parsedDocument;
        try (InputStream inputStream = fileStorageService.read(document.getStorageKey())) {
            parsedDocument = documentParser.parse(document.getFileExt(), inputStream);
        }

        updateDocumentStatus(document.getId(), DocumentStatus.PARSED);
        String cleanText = textCleaner.clean(parsedDocument.getText());
        List<TextChunk> textChunks = textChunker.chunk(cleanText);
        if (textChunks.isEmpty()) {
            throw new IllegalArgumentException("Document has no readable text");
        }

        updateDocumentStatus(document.getId(), DocumentStatus.CHUNKING);
        chunkMapper.physicalDeleteByDocumentId(document.getId());
        documentChunkIndexer.deleteByDocumentId(document.getId());

        updateDocumentStatus(document.getId(), DocumentStatus.EMBEDDING);
        LocalDateTime now = LocalDateTime.now();
        for (TextChunk textChunk : textChunks) {
            DocumentChunk chunk = buildChunk(document, textChunk, now);
            chunkMapper.insert(chunk);
            chunk.setEsDocId("chunk-" + chunk.getId());
            chunkMapper.updateById(chunk);
            documentChunkIndexer.index(document, chunk, textChunk.getContent(),
                    embeddingService.embed(textChunk.getContent()));
        }

        documentMapper.update(null, new LambdaUpdateWrapper<KnowledgeDocument>()
                .eq(KnowledgeDocument::getId, document.getId())
                .set(KnowledgeDocument::getStatus, DocumentStatus.INDEXED)
                .set(KnowledgeDocument::getChunkCount, textChunks.size())
                .set(KnowledgeDocument::getLastError, null)
                .set(KnowledgeDocument::getIndexedAt, LocalDateTime.now())
                .set(KnowledgeDocument::getUpdatedAt, LocalDateTime.now()));
        finishTask(taskLog.getId(), DocProcessTaskStatus.SUCCESS, null);
    }

    @Transactional(rollbackFor = Exception.class)
    protected DocProcessTaskLog createTaskLog(DocumentProcessEvent event, String taskType) {
        LocalDateTime now = LocalDateTime.now();
        DocProcessTaskLog taskLog = new DocProcessTaskLog();
        taskLog.setEventId(event.getEventId());
        taskLog.setUserId(event.getUserId());
        taskLog.setKnowledgeBaseId(event.getKnowledgeBaseId());
        taskLog.setDocumentId(event.getDocumentId());
        taskLog.setTaskType(taskType);
        taskLog.setStatus(DocProcessTaskStatus.PROCESSING);
        taskLog.setRetryCount(0);
        taskLog.setStartedAt(now);
        taskLog.setCreatedAt(now);
        taskLog.setUpdatedAt(now);
        try {
            taskLogMapper.insert(taskLog);
            return taskLog;
        } catch (DuplicateKeyException ex) {
            return null;
        }
    }

    private DocumentChunk buildChunk(KnowledgeDocument document, TextChunk textChunk, LocalDateTime now) {
        DocumentChunk chunk = new DocumentChunk();
        chunk.setUserId(document.getUserId());
        chunk.setKnowledgeBaseId(document.getKnowledgeBaseId());
        chunk.setDocumentId(document.getId());
        chunk.setChunkIndex(textChunk.getIndex());
        chunk.setContentPreview(preview(textChunk.getContent()));
        chunk.setContentHash(sha256(textChunk.getContent()));
        chunk.setTokenCount(estimateTokenCount(textChunk.getContent()));
        chunk.setEsDocId("chunk-" + UUID.randomUUID());
        chunk.setStatus(DocumentChunkStatus.NORMAL);
        chunk.setCreatedAt(now);
        chunk.setUpdatedAt(now);
        chunk.setDeleted(0);
        return chunk;
    }

    private void updateDocumentStatus(Long documentId, String status) {
        documentMapper.update(null, new LambdaUpdateWrapper<KnowledgeDocument>()
                .eq(KnowledgeDocument::getId, documentId)
                .set(KnowledgeDocument::getStatus, status)
                .set(KnowledgeDocument::getUpdatedAt, LocalDateTime.now()));
    }

    private void markDocumentFailed(Long documentId, String message) {
        documentMapper.update(null, new LambdaUpdateWrapper<KnowledgeDocument>()
                .eq(KnowledgeDocument::getId, documentId)
                .set(KnowledgeDocument::getStatus, DocumentStatus.FAILED)
                .set(KnowledgeDocument::getLastError, message)
                .set(KnowledgeDocument::getUpdatedAt, LocalDateTime.now()));
    }

    private void finishTask(Long taskLogId, String status, String errorMessage) {
        taskLogMapper.update(null, new LambdaUpdateWrapper<DocProcessTaskLog>()
                .eq(DocProcessTaskLog::getId, taskLogId)
                .set(DocProcessTaskLog::getStatus, status)
                .set(DocProcessTaskLog::getErrorMessage, errorMessage)
                .set(DocProcessTaskLog::getFinishedAt, LocalDateTime.now())
                .set(DocProcessTaskLog::getUpdatedAt, LocalDateTime.now()));
    }

    private void releaseLock(String lockKey, String eventId) {
        String currentValue = stringRedisTemplate.opsForValue().get(lockKey);
        if (eventId.equals(currentValue)) {
            stringRedisTemplate.delete(lockKey);
        }
    }

    private String preview(String content) {
        if (content == null) {
            return null;
        }
        String normalized = content.replaceAll("\\s+", " ").trim();
        return normalized.length() <= 512 ? normalized : normalized.substring(0, 512);
    }

    private int estimateTokenCount(String content) {
        if (content == null || content.isBlank()) {
            return 0;
        }
        return Math.max(1, content.length() / 4);
    }

    private String sha256(String content) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(content.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private String truncate(String message) {
        String safeMessage = StringUtils.hasText(message) ? message : "Document processing failed";
        return safeMessage.length() <= ERROR_MESSAGE_MAX_LENGTH
                ? safeMessage
                : safeMessage.substring(0, ERROR_MESSAGE_MAX_LENGTH);
    }
}
