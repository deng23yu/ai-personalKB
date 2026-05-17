package com.example.aikb.chat.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.example.aikb.ai.mq.AiCallLogEvent;
import com.example.aikb.ai.mq.AiCallLogProducer;
import com.example.aikb.chat.api.dto.AskRequest;
import com.example.aikb.chat.api.dto.AskResponse;
import com.example.aikb.chat.api.dto.ReferenceResponse;
import com.example.aikb.chat.api.dto.TokenUsageResponse;
import com.example.aikb.chat.domain.ChatMessage;
import com.example.aikb.chat.domain.ChatRole;
import com.example.aikb.chat.domain.ChatSession;
import com.example.aikb.chat.domain.ChatSessionStatus;
import com.example.aikb.chat.mapper.ChatMessageMapper;
import com.example.aikb.chat.mapper.ChatSessionMapper;
import com.example.aikb.chat.service.RagChatService;
import com.example.aikb.common.exception.BusinessException;
import com.example.aikb.common.exception.ErrorCode;
import com.example.aikb.infrastructure.ai.AiAnswer;
import com.example.aikb.infrastructure.ai.AiClient;
import com.example.aikb.infrastructure.redis.RedisKey;
import com.example.aikb.infrastructure.search.ChunkSearchResult;
import com.example.aikb.infrastructure.search.ChunkSearchService;
import com.example.aikb.kb.domain.KnowledgeBase;
import com.example.aikb.kb.domain.KnowledgeBaseStatus;
import com.example.aikb.kb.mapper.KnowledgeBaseMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@Service
public class RagChatServiceImpl implements RagChatService {

    private static final int DEFAULT_TOP_K = 5;
    private static final int MAX_TOP_K = 10;
    private static final int QUESTION_MINUTE_LIMIT = 20;
    private static final int QUESTION_DAY_LIMIT = 200;
    private static final long SSE_TIMEOUT_MS = 120_000L;

    @Value("${app.ai.provider:mock}")
    private String aiProvider;
    @Value("${app.ai.model:mock-chat}")
    private String aiModel;
    @Value("${app.rag.qa-cache-ttl-minutes:30}")
    private long qaCacheTtlMinutes;
    @Value("${app.elasticsearch.hybrid-search-enabled:true}")
    private boolean hybridSearchEnabled;

    private final KnowledgeBaseMapper knowledgeBaseMapper;
    private final ChatSessionMapper chatSessionMapper;
    private final ChatMessageMapper chatMessageMapper;
    private final ChunkSearchService chunkSearchService;
    private final AiClient aiClient;
    private final AiCallLogProducer aiCallLogProducer;
    private final StringRedisTemplate stringRedisTemplate;
    private final ObjectMapper objectMapper;

    public RagChatServiceImpl(KnowledgeBaseMapper knowledgeBaseMapper,
            ChatSessionMapper chatSessionMapper,
            ChatMessageMapper chatMessageMapper,
            ChunkSearchService chunkSearchService,
            AiClient aiClient,
            AiCallLogProducer aiCallLogProducer,
            StringRedisTemplate stringRedisTemplate,
            ObjectMapper objectMapper) {
        this.knowledgeBaseMapper = knowledgeBaseMapper;
        this.chatSessionMapper = chatSessionMapper;
        this.chatMessageMapper = chatMessageMapper;
        this.chunkSearchService = chunkSearchService;
        this.aiClient = aiClient;
        this.aiCallLogProducer = aiCallLogProducer;
        this.stringRedisTemplate = stringRedisTemplate;
        this.objectMapper = objectMapper;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AskResponse ask(Long kbId, AskRequest request) {
        long startedAt = System.currentTimeMillis();
        Long userId = StpUtil.getLoginIdAsLong();
        requireOwnedKnowledgeBase(userId, kbId);
        enforceQuestionLimit(userId);

        String question = normalizeQuestion(request.getQuestion());
        int topK = normalizeTopK(request.getTopK());
        ChatSession session = resolveSession(userId, kbId, request.getSessionId(), question);
        CachedAnswer cachedAnswer = readCachedAnswer(kbId, question, topK);
        if (cachedAnswer != null) {
            return buildCachedResponse(userId, kbId, session, question, cachedAnswer, startedAt);
        }

        List<Double> queryVector = queryEmbedding(question);
        List<ChunkSearchResult> searchResults = chunkSearchService.searchHybrid(userId, kbId, question,
                queryVector, topK);
        List<String> contexts = searchResults.stream()
                .map(ChunkSearchResult::getContent)
                .filter(StringUtils::hasText)
                .toList();
        List<ReferenceResponse> references = searchResults.stream()
                .map(ReferenceResponse::from)
                .toList();

        AiAnswer aiAnswer;
        try {
            aiAnswer = aiClient.chat(question, contexts);
        } catch (Exception ex) {
            throw new BusinessException(ErrorCode.AI_CALL_FAILED, "AI service call failed");
        }

        LocalDateTime now = LocalDateTime.now();
        ChatMessage userMessage = buildMessage(userId, kbId, session.getId(), ChatRole.USER, question, null, null, now);
        chatMessageMapper.insert(userMessage);

        int latencyMs = Math.toIntExact(Math.min(Integer.MAX_VALUE, System.currentTimeMillis() - startedAt));
        ChatMessage assistantMessage = buildMessage(
                userId,
                kbId,
                session.getId(),
                ChatRole.ASSISTANT,
                aiAnswer.getContent(),
                toJson(references),
                aiAnswer,
                now
        );
        assistantMessage.setLatencyMs(latencyMs);
        chatMessageMapper.insert(assistantMessage);
        sendAiCallLog(userId, kbId, session.getId(), assistantMessage.getId(), aiAnswer, latencyMs, now);

        updateSessionAfterAsk(session.getId(), aiAnswer.getContent(), now);
        incrementQuestionCount(kbId);
        writeCachedAnswer(kbId, question, topK, aiAnswer, references);

        AskResponse response = new AskResponse();
        response.setSessionId(session.getId());
        response.setUserMessageId(userMessage.getId());
        response.setAssistantMessageId(assistantMessage.getId());
        response.setAnswer(aiAnswer.getContent());
        response.setReferences(references);
        response.setUsage(new TokenUsageResponse(
                aiAnswer.getPromptTokens(),
                aiAnswer.getCompletionTokens(),
                aiAnswer.getTotalTokens()
        ));
        response.setLatencyMs(latencyMs);
        response.setCached(false);
        return response;
    }

    @Override
    public SseEmitter askStream(Long kbId, AskRequest request) {
        Long userId = StpUtil.getLoginIdAsLong();
        SseEmitter emitter = new SseEmitter(SSE_TIMEOUT_MS);
        CompletableFuture.runAsync(() -> doAskStream(userId, kbId, request, emitter));
        return emitter;
    }

    private void doAskStream(Long userId, Long kbId, AskRequest request, SseEmitter emitter) {
        long startedAt = System.currentTimeMillis();
        try {
            requireOwnedKnowledgeBase(userId, kbId);
            enforceQuestionLimit(userId);

            String question = normalizeQuestion(request.getQuestion());
            int topK = normalizeTopK(request.getTopK());
            ChatSession session = resolveSession(userId, kbId, request.getSessionId(), question);

            CachedAnswer cachedAnswer = readCachedAnswer(kbId, question, topK);
            if (cachedAnswer != null) {
                AskResponse response = buildCachedResponse(userId, kbId, session, question, cachedAnswer, startedAt);
                streamCompletedAnswer(emitter, response);
                return;
            }

            List<Double> queryVector = queryEmbedding(question);
            List<ChunkSearchResult> searchResults = chunkSearchService.searchHybrid(userId, kbId, question,
                    queryVector, topK);
            List<String> contexts = searchResults.stream()
                    .map(ChunkSearchResult::getContent)
                    .filter(StringUtils::hasText)
                    .toList();
            List<ReferenceResponse> references = searchResults.stream()
                    .map(ReferenceResponse::from)
                    .toList();

            LocalDateTime now = LocalDateTime.now();
            ChatMessage userMessage = buildMessage(userId, kbId, session.getId(), ChatRole.USER, question, null,
                    null, now);
            chatMessageMapper.insert(userMessage);
            sendEvent(emitter, "metadata", Map.of(
                    "sessionId", session.getId(),
                    "userMessageId", userMessage.getId(),
                    "cached", false));
            sendEvent(emitter, "references", references);

            AiAnswer aiAnswer = aiClient.chatStream(question, contexts,
                    delta -> sendEvent(emitter, "delta", Map.of("content", delta)));

            int latencyMs = Math.toIntExact(Math.min(Integer.MAX_VALUE, System.currentTimeMillis() - startedAt));
            ChatMessage assistantMessage = buildMessage(
                    userId,
                    kbId,
                    session.getId(),
                    ChatRole.ASSISTANT,
                    aiAnswer.getContent(),
                    toJson(references),
                    aiAnswer,
                    now
            );
            assistantMessage.setLatencyMs(latencyMs);
            chatMessageMapper.insert(assistantMessage);
            sendAiCallLog(userId, kbId, session.getId(), assistantMessage.getId(), aiAnswer, latencyMs, now);
            updateSessionAfterAsk(session.getId(), aiAnswer.getContent(), now);
            incrementQuestionCount(kbId);
            writeCachedAnswer(kbId, question, topK, aiAnswer, references);

            AskResponse response = new AskResponse();
            response.setSessionId(session.getId());
            response.setUserMessageId(userMessage.getId());
            response.setAssistantMessageId(assistantMessage.getId());
            response.setAnswer(aiAnswer.getContent());
            response.setReferences(references);
            response.setUsage(new TokenUsageResponse(
                    aiAnswer.getPromptTokens(),
                    aiAnswer.getCompletionTokens(),
                    aiAnswer.getTotalTokens()
            ));
            response.setLatencyMs(latencyMs);
            response.setCached(false);
            sendEvent(emitter, "done", response);
            emitter.complete();
        } catch (BusinessException ex) {
            sendEvent(emitter, "error", Map.of("code", ex.getErrorCode().getCode(), "message", ex.getMessage()));
            emitter.complete();
        } catch (Exception ex) {
            sendEvent(emitter, "error", Map.of(
                    "code", ErrorCode.INTERNAL_ERROR.getCode(),
                    "message", "Stream ask failed"));
            emitter.complete();
        }
    }

    private void streamCompletedAnswer(SseEmitter emitter, AskResponse response) {
        sendEvent(emitter, "metadata", Map.of(
                "sessionId", response.getSessionId(),
                "userMessageId", response.getUserMessageId(),
                "assistantMessageId", response.getAssistantMessageId(),
                "cached", response.getCached()));
        sendEvent(emitter, "references", response.getReferences());
        streamText(emitter, response.getAnswer());
        sendEvent(emitter, "done", response);
        emitter.complete();
    }

    private void streamText(SseEmitter emitter, String text) {
        if (text == null) {
            return;
        }
        int size = 24;
        for (int start = 0; start < text.length(); start += size) {
            int end = Math.min(start + size, text.length());
            sendEvent(emitter, "delta", Map.of("content", text.substring(start, end)));
        }
    }

    private void sendEvent(SseEmitter emitter, String name, Object data) {
        try {
            emitter.send(SseEmitter.event().name(name).data(data));
        } catch (Exception ex) {
            throw new IllegalStateException("SSE send failed", ex);
        }
    }

    private AskResponse buildCachedResponse(Long userId, Long kbId, ChatSession session, String question,
            CachedAnswer cachedAnswer, long startedAt) {
        LocalDateTime now = LocalDateTime.now();
        ChatMessage userMessage = buildMessage(userId, kbId, session.getId(), ChatRole.USER, question, null, null, now);
        chatMessageMapper.insert(userMessage);

        AiAnswer aiAnswer = cachedAnswer.toAiAnswer();
        int latencyMs = Math.toIntExact(Math.min(Integer.MAX_VALUE, System.currentTimeMillis() - startedAt));
        ChatMessage assistantMessage = buildMessage(
                userId,
                kbId,
                session.getId(),
                ChatRole.ASSISTANT,
                cachedAnswer.getAnswer(),
                toJson(cachedAnswer.getReferences()),
                aiAnswer,
                now
        );
        assistantMessage.setLatencyMs(latencyMs);
        chatMessageMapper.insert(assistantMessage);

        updateSessionAfterAsk(session.getId(), cachedAnswer.getAnswer(), now);
        incrementQuestionCount(kbId);

        AskResponse response = new AskResponse();
        response.setSessionId(session.getId());
        response.setUserMessageId(userMessage.getId());
        response.setAssistantMessageId(assistantMessage.getId());
        response.setAnswer(cachedAnswer.getAnswer());
        response.setReferences(cachedAnswer.getReferences());
        response.setUsage(new TokenUsageResponse(
                cachedAnswer.getPromptTokens(),
                cachedAnswer.getCompletionTokens(),
                cachedAnswer.getTotalTokens()
        ));
        response.setLatencyMs(latencyMs);
        response.setCached(true);
        return response;
    }

    private void sendAiCallLog(Long userId, Long kbId, Long sessionId, Long messageId,
            AiAnswer aiAnswer, int latencyMs, LocalDateTime now) {
        AiCallLogEvent event = new AiCallLogEvent();
        event.setEventId("chat-" + messageId);
        event.setUserId(userId);
        event.setKnowledgeBaseId(kbId);
        event.setSessionId(sessionId);
        event.setMessageId(messageId);
        event.setCallType("CHAT");
        event.setProvider(aiProvider);
        event.setModelName(aiModel);
        event.setPromptTokens(aiAnswer.getPromptTokens());
        event.setCompletionTokens(aiAnswer.getCompletionTokens());
        event.setTotalTokens(aiAnswer.getTotalTokens());
        event.setLatencyMs(latencyMs);
        event.setSuccess(1);
        event.setOccurredAt(now);
        aiCallLogProducer.sendChatCompleted(event);
    }

    private ChatMessage buildMessage(Long userId, Long kbId, Long sessionId, String role, String content,
            String referencesJson, AiAnswer aiAnswer, LocalDateTime now) {
        ChatMessage message = new ChatMessage();
        message.setUserId(userId);
        message.setKnowledgeBaseId(kbId);
        message.setSessionId(sessionId);
        message.setRole(role);
        message.setContent(content);
        message.setReferencesJson(referencesJson);
        if (aiAnswer != null) {
            message.setPromptTokens(aiAnswer.getPromptTokens());
            message.setCompletionTokens(aiAnswer.getCompletionTokens());
            message.setTotalTokens(aiAnswer.getTotalTokens());
        }
        message.setCreatedAt(now);
        message.setUpdatedAt(now);
        message.setDeleted(0);
        return message;
    }

    private ChatSession resolveSession(Long userId, Long kbId, Long sessionId, String question) {
        if (sessionId == null) {
            LocalDateTime now = LocalDateTime.now();
            ChatSession session = new ChatSession();
            session.setUserId(userId);
            session.setKnowledgeBaseId(kbId);
            session.setTitle(defaultTitle(question));
            session.setLastMessage(question);
            session.setMessageCount(0);
            session.setStatus(ChatSessionStatus.NORMAL);
            session.setCreatedAt(now);
            session.setUpdatedAt(now);
            session.setDeleted(0);
            chatSessionMapper.insert(session);
            return session;
        }
        ChatSession session = chatSessionMapper.selectOne(new LambdaQueryWrapper<ChatSession>()
                .eq(ChatSession::getId, sessionId)
                .eq(ChatSession::getUserId, userId)
                .eq(ChatSession::getKnowledgeBaseId, kbId)
                .eq(ChatSession::getStatus, ChatSessionStatus.NORMAL)
                .last("LIMIT 1"));
        if (session == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "Chat session not found");
        }
        return session;
    }

    private void updateSessionAfterAsk(Long sessionId, String answer, LocalDateTime now) {
        chatSessionMapper.update(null, new LambdaUpdateWrapper<ChatSession>()
                .eq(ChatSession::getId, sessionId)
                .set(ChatSession::getLastMessage, preview(answer, 512))
                .setSql("message_count = message_count + 2")
                .set(ChatSession::getUpdatedAt, now));
    }

    private void incrementQuestionCount(Long kbId) {
        knowledgeBaseMapper.update(null, new LambdaUpdateWrapper<KnowledgeBase>()
                .eq(KnowledgeBase::getId, kbId)
                .setSql("question_count = question_count + 1")
                .set(KnowledgeBase::getUpdatedAt, LocalDateTime.now()));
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

    private void enforceQuestionLimit(Long userId) {
        LocalDateTime now = LocalDateTime.now();
        String minute = "%04d%02d%02d%02d%02d".formatted(
                now.getYear(), now.getMonthValue(), now.getDayOfMonth(), now.getHour(), now.getMinute());
        long minuteCount = incrementWithTtl(RedisKey.questionMinuteLimit(userId, minute), Duration.ofMinutes(2));
        long dayCount = incrementWithTtl(RedisKey.questionDayLimit(userId, LocalDate.now()), Duration.ofDays(2));
        if (minuteCount > QUESTION_MINUTE_LIMIT || dayCount > QUESTION_DAY_LIMIT) {
            throw new BusinessException(ErrorCode.TOO_MANY_REQUESTS, "Question rate limit exceeded");
        }
    }

    private long incrementWithTtl(String key, Duration ttl) {
        Long count = stringRedisTemplate.opsForValue().increment(key);
        if (count != null && count == 1L) {
            stringRedisTemplate.expire(key, ttl);
        }
        return count == null ? 0 : count;
    }

    private String normalizeQuestion(String question) {
        String normalized = question == null ? null : question.trim();
        if (!StringUtils.hasText(normalized)) {
            throw new BusinessException(ErrorCode.BAD_REQUEST, "Question is required");
        }
        return normalized;
    }

    private int normalizeTopK(Integer topK) {
        if (topK == null) {
            return DEFAULT_TOP_K;
        }
        return Math.max(1, Math.min(MAX_TOP_K, topK));
    }

    private String defaultTitle(String question) {
        return preview(question, 32);
    }

    private String preview(String text, int maxLength) {
        if (text == null) {
            return null;
        }
        String normalized = text.replaceAll("\\s+", " ").trim();
        return normalized.length() <= maxLength ? normalized : normalized.substring(0, maxLength);
    }

    private String toJson(List<ReferenceResponse> references) {
        try {
            return objectMapper.writeValueAsString(references);
        } catch (JsonProcessingException ex) {
            return "[]";
        }
    }

    private List<Double> queryEmbedding(String question) {
        if (!hybridSearchEnabled) {
            return null;
        }
        try {
            return aiClient.embedding(question);
        } catch (Exception ignored) {
            return null;
        }
    }

    private CachedAnswer readCachedAnswer(Long kbId, String question, int topK) {
        String value = stringRedisTemplate.opsForValue().get(cacheKey(kbId, question, topK));
        if (!StringUtils.hasText(value)) {
            return null;
        }
        try {
            return objectMapper.readValue(value, CachedAnswer.class);
        } catch (JsonProcessingException ex) {
            return null;
        }
    }

    private void writeCachedAnswer(Long kbId, String question, int topK, AiAnswer aiAnswer,
            List<ReferenceResponse> references) {
        CachedAnswer cachedAnswer = new CachedAnswer();
        cachedAnswer.setAnswer(aiAnswer.getContent());
        cachedAnswer.setReferences(references);
        cachedAnswer.setPromptTokens(aiAnswer.getPromptTokens());
        cachedAnswer.setCompletionTokens(aiAnswer.getCompletionTokens());
        cachedAnswer.setTotalTokens(aiAnswer.getTotalTokens());
        try {
            stringRedisTemplate.opsForValue().set(
                    cacheKey(kbId, question, topK),
                    objectMapper.writeValueAsString(cachedAnswer),
                    Duration.ofMinutes(qaCacheTtlMinutes)
            );
        } catch (JsonProcessingException ignored) {
        }
    }

    private String cacheKey(Long kbId, String question, int topK) {
        return RedisKey.qaCache(kbId, sha256(question + "|" + topK));
    }

    private String sha256(String text) {
        try {
            byte[] digest = MessageDigest.getInstance("SHA-256")
                    .digest(text.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(digest);
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private static class CachedAnswer {

        private String answer;
        private List<ReferenceResponse> references;
        private int promptTokens;
        private int completionTokens;
        private int totalTokens;

        public CachedAnswer() {
        }

        AiAnswer toAiAnswer() {
            AiAnswer aiAnswer = new AiAnswer();
            aiAnswer.setContent(answer);
            aiAnswer.setPromptTokens(promptTokens);
            aiAnswer.setCompletionTokens(completionTokens);
            aiAnswer.setTotalTokens(totalTokens);
            return aiAnswer;
        }

        public String getAnswer() { return answer; }
        public void setAnswer(String answer) { this.answer = answer; }
        public List<ReferenceResponse> getReferences() { return references; }
        public void setReferences(List<ReferenceResponse> references) { this.references = references; }
        public int getPromptTokens() { return promptTokens; }
        public void setPromptTokens(int promptTokens) { this.promptTokens = promptTokens; }
        public int getCompletionTokens() { return completionTokens; }
        public void setCompletionTokens(int completionTokens) { this.completionTokens = completionTokens; }
        public int getTotalTokens() { return totalTokens; }
        public void setTotalTokens(int totalTokens) { this.totalTokens = totalTokens; }
    }
}
