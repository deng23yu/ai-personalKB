package com.example.aikb.job.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.example.aikb.doc.domain.DocumentStatus;
import com.example.aikb.doc.domain.KnowledgeDocument;
import com.example.aikb.doc.mapper.KnowledgeDocumentMapper;
import com.example.aikb.doc.mq.DocumentProcessEvent;
import com.example.aikb.doc.mq.DocumentProcessProducer;
import com.example.aikb.infrastructure.redis.RedisKey;
import com.example.aikb.job.domain.UsageAggregate;
import com.example.aikb.job.domain.UserDailyUsage;
import com.example.aikb.job.mapper.UserDailyUsageMapper;
import com.example.aikb.job.service.JobMaintenanceService;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class JobMaintenanceServiceImpl implements JobMaintenanceService {

    private static final Logger log = LoggerFactory.getLogger(JobMaintenanceServiceImpl.class);
    private static final List<String> STALE_STATUSES = List.of(
            DocumentStatus.UPLOADED,
            DocumentStatus.PARSING,
            DocumentStatus.PARSED,
            DocumentStatus.CHUNKING,
            DocumentStatus.EMBEDDING
    );

    private final KnowledgeDocumentMapper documentMapper;
    private final UserDailyUsageMapper userDailyUsageMapper;
    private final DocumentProcessProducer documentProcessProducer;
    private final StringRedisTemplate stringRedisTemplate;
    private final Path tempPath;
    private final int failedRetryBatchSize;
    private final int staleRetryBatchSize;
    private final int maxAutoRetryCount;
    private final int failedRetryMinAgeMinutes;
    private final int staleMinAgeMinutes;
    private final int tempRetentionHours;
    private final int tempCleanBatchSize;

    public JobMaintenanceServiceImpl(KnowledgeDocumentMapper documentMapper,
            UserDailyUsageMapper userDailyUsageMapper,
            DocumentProcessProducer documentProcessProducer,
            StringRedisTemplate stringRedisTemplate,
            @Value("${app.storage.temp-path:../storage/tmp}") String tempPath,
            @Value("${app.jobs.failed-doc-retry.batch-size:50}") int failedRetryBatchSize,
            @Value("${app.jobs.stale-doc-compensate.batch-size:50}") int staleRetryBatchSize,
            @Value("${app.jobs.doc-auto-retry.max-count:3}") int maxAutoRetryCount,
            @Value("${app.jobs.failed-doc-retry.min-age-minutes:5}") int failedRetryMinAgeMinutes,
            @Value("${app.jobs.stale-doc-compensate.min-age-minutes:30}") int staleMinAgeMinutes,
            @Value("${app.jobs.temp-file-clean.retention-hours:24}") int tempRetentionHours,
            @Value("${app.jobs.temp-file-clean.batch-size:500}") int tempCleanBatchSize) {
        this.documentMapper = documentMapper;
        this.userDailyUsageMapper = userDailyUsageMapper;
        this.documentProcessProducer = documentProcessProducer;
        this.stringRedisTemplate = stringRedisTemplate;
        this.tempPath = Path.of(tempPath).toAbsolutePath().normalize();
        this.failedRetryBatchSize = failedRetryBatchSize;
        this.staleRetryBatchSize = staleRetryBatchSize;
        this.maxAutoRetryCount = maxAutoRetryCount;
        this.failedRetryMinAgeMinutes = failedRetryMinAgeMinutes;
        this.staleMinAgeMinutes = staleMinAgeMinutes;
        this.tempRetentionHours = tempRetentionHours;
        this.tempCleanBatchSize = tempCleanBatchSize;
    }

    @Override
    public int retryFailedDocuments() {
        LocalDateTime threshold = LocalDateTime.now().minusMinutes(failedRetryMinAgeMinutes);
        List<KnowledgeDocument> documents = documentMapper.selectList(new LambdaQueryWrapper<KnowledgeDocument>()
                .eq(KnowledgeDocument::getStatus, DocumentStatus.FAILED)
                .lt(KnowledgeDocument::getUpdatedAt, threshold)
                .lt(KnowledgeDocument::getRetryCount, maxAutoRetryCount)
                .orderByAsc(KnowledgeDocument::getUpdatedAt)
                .last("LIMIT " + failedRetryBatchSize));
        int submitted = 0;
        for (KnowledgeDocument document : documents) {
            if (submitRebuild(document, DocumentStatus.FAILED)) {
                submitted++;
            }
        }
        return submitted;
    }

    @Override
    public int compensateStaleDocuments() {
        LocalDateTime threshold = LocalDateTime.now().minusMinutes(staleMinAgeMinutes);
        List<KnowledgeDocument> documents = documentMapper.selectList(new LambdaQueryWrapper<KnowledgeDocument>()
                .in(KnowledgeDocument::getStatus, STALE_STATUSES)
                .lt(KnowledgeDocument::getUpdatedAt, threshold)
                .lt(KnowledgeDocument::getRetryCount, maxAutoRetryCount)
                .orderByAsc(KnowledgeDocument::getUpdatedAt)
                .last("LIMIT " + staleRetryBatchSize));
        int submitted = 0;
        for (KnowledgeDocument document : documents) {
            if (Boolean.TRUE.equals(stringRedisTemplate.hasKey(RedisKey.documentLock(document.getId())))) {
                continue;
            }
            if (submitRebuild(document, document.getStatus())) {
                submitted++;
            }
        }
        return submitted;
    }

    @Override
    public int cleanExpiredTempFiles() {
        if (!Files.exists(tempPath)) {
            return 0;
        }
        Instant expiredBefore = Instant.now().minusSeconds(tempRetentionHours * 3600L);
        int[] cleaned = {0};
        try (Stream<Path> paths = Files.walk(tempPath)) {
            paths.filter(Files::isRegularFile)
                    .filter(path -> isExpired(path, expiredBefore))
                    .limit(tempCleanBatchSize)
                    .forEach(path -> {
                        try {
                            Files.deleteIfExists(path);
                            cleaned[0]++;
                        } catch (IOException ex) {
                            log.warn("Clean temp file failed, path={}", path, ex);
                        }
                    });
        } catch (IOException ex) {
            log.warn("Walk temp path failed, path={}", tempPath, ex);
        }
        cleanEmptyDirectories();
        return cleaned[0];
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int statDailyUsage(LocalDate statDate) {
        LocalDate safeDate = statDate == null ? LocalDate.now().minusDays(1) : statDate;
        LocalDateTime startAt = safeDate.atStartOfDay();
        LocalDateTime endAt = safeDate.plusDays(1).atStartOfDay();
        Map<Long, UserDailyUsage> usages = new HashMap<>();

        for (UsageAggregate aggregate : userDailyUsageMapper.selectUploadUsage(startAt, endAt)) {
            UserDailyUsage usage = usages.computeIfAbsent(aggregate.getUserId(), userId -> newUsage(userId, safeDate));
            usage.setUploadCount(nullToZeroInt(aggregate.getUploadCount()));
        }
        for (UsageAggregate aggregate : userDailyUsageMapper.selectQuestionUsage(startAt, endAt)) {
            UserDailyUsage usage = usages.computeIfAbsent(aggregate.getUserId(), userId -> newUsage(userId, safeDate));
            usage.setQuestionCount(nullToZeroInt(aggregate.getQuestionCount()));
        }
        for (UsageAggregate aggregate : userDailyUsageMapper.selectAiUsage(startAt, endAt)) {
            UserDailyUsage usage = usages.computeIfAbsent(aggregate.getUserId(), userId -> newUsage(userId, safeDate));
            usage.setPromptTokens(nullToZero(aggregate.getPromptTokens()));
            usage.setCompletionTokens(nullToZero(aggregate.getCompletionTokens()));
            usage.setTotalTokens(nullToZero(aggregate.getTotalTokens()));
        }

        usages.values().forEach(this::upsertUsage);
        return usages.size();
    }

    private boolean submitRebuild(KnowledgeDocument document, String expectedStatus) {
        int updated = documentMapper.update(null, new LambdaUpdateWrapper<KnowledgeDocument>()
                .eq(KnowledgeDocument::getId, document.getId())
                .eq(KnowledgeDocument::getStatus, expectedStatus)
                .set(KnowledgeDocument::getStatus, DocumentStatus.UPLOADED)
                .setSql("retry_count = retry_count + 1")
                .set(KnowledgeDocument::getLastError, null)
                .set(KnowledgeDocument::getUpdatedAt, LocalDateTime.now()));
        if (updated == 0) {
            return false;
        }
        documentProcessProducer.sendRebuild(buildProcessEvent(document));
        return true;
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

    private boolean isExpired(Path path, Instant expiredBefore) {
        try {
            return Files.getLastModifiedTime(path).toInstant().isBefore(expiredBefore);
        } catch (IOException ex) {
            return false;
        }
    }

    private void cleanEmptyDirectories() {
        try (Stream<Path> paths = Files.walk(tempPath)) {
            paths.filter(Files::isDirectory)
                    .filter(path -> !path.equals(tempPath))
                    .sorted((left, right) -> right.getNameCount() - left.getNameCount())
                    .forEach(path -> {
                        try {
                            Files.deleteIfExists(path);
                        } catch (IOException ignored) {
                        }
                    });
        } catch (IOException ex) {
            log.warn("Clean temp directories failed, path={}", tempPath, ex);
        }
    }

    private UserDailyUsage newUsage(Long userId, LocalDate statDate) {
        UserDailyUsage usage = new UserDailyUsage();
        usage.setUserId(userId);
        usage.setStatDate(statDate);
        usage.setUploadCount(0);
        usage.setQuestionCount(0);
        usage.setPromptTokens(0L);
        usage.setCompletionTokens(0L);
        usage.setTotalTokens(0L);
        return usage;
    }

    private void upsertUsage(UserDailyUsage usage) {
        LocalDateTime now = LocalDateTime.now();
        UserDailyUsage existing = userDailyUsageMapper.selectOne(new LambdaQueryWrapper<UserDailyUsage>()
                .eq(UserDailyUsage::getUserId, usage.getUserId())
                .eq(UserDailyUsage::getStatDate, usage.getStatDate())
                .last("LIMIT 1"));
        usage.setUpdatedAt(now);
        if (existing == null) {
            usage.setCreatedAt(now);
            userDailyUsageMapper.insert(usage);
            return;
        }
        usage.setId(existing.getId());
        usage.setCreatedAt(existing.getCreatedAt());
        userDailyUsageMapper.updateById(usage);
    }

    private int nullToZeroInt(Long value) {
        if (value == null) {
            return 0;
        }
        return value > Integer.MAX_VALUE ? Integer.MAX_VALUE : value.intValue();
    }

    private long nullToZero(Long value) {
        return value == null ? 0L : value;
    }
}
