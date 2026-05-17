package com.example.aikb.ai.mq;

import com.example.aikb.admin.domain.AiCallLog;
import com.example.aikb.admin.mapper.AiCallLogMapper;
import java.time.LocalDateTime;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

@Component
@RocketMQMessageListener(
        topic = AiLogMqConstant.TOPIC_AI_LOG,
        consumerGroup = "ai-kb-ai-log-consumer",
        selectorExpression = AiLogMqConstant.TAG_CHAT_COMPLETED
)
public class AiCallLogConsumer implements RocketMQListener<AiCallLogEvent> {

    private static final Logger log = LoggerFactory.getLogger(AiCallLogConsumer.class);

    private final AiCallLogMapper aiCallLogMapper;

    public AiCallLogConsumer(AiCallLogMapper aiCallLogMapper) {
        this.aiCallLogMapper = aiCallLogMapper;
    }

    @Override
    public void onMessage(AiCallLogEvent event) {
        if (event == null || !StringUtils.hasText(event.getEventId())) {
            log.warn("Skip invalid AI call log event: {}", event);
            return;
        }
        try {
            aiCallLogMapper.insert(toLog(event));
        } catch (DuplicateKeyException ex) {
            log.info("Skip duplicated AI call log event, eventId={}", event.getEventId());
        }
    }

    private AiCallLog toLog(AiCallLogEvent event) {
        AiCallLog log = new AiCallLog();
        log.setEventId(event.getEventId());
        log.setUserId(event.getUserId());
        log.setKnowledgeBaseId(event.getKnowledgeBaseId());
        log.setSessionId(event.getSessionId());
        log.setMessageId(event.getMessageId());
        log.setCallType(event.getCallType());
        log.setProvider(event.getProvider());
        log.setModelName(event.getModelName());
        log.setPromptTokens(event.getPromptTokens());
        log.setCompletionTokens(event.getCompletionTokens());
        log.setTotalTokens(event.getTotalTokens());
        log.setLatencyMs(event.getLatencyMs());
        log.setSuccess(event.getSuccess());
        log.setErrorCode(event.getErrorCode());
        log.setErrorMessage(event.getErrorMessage());
        log.setCreatedAt(event.getOccurredAt() == null ? LocalDateTime.now() : event.getOccurredAt());
        return log;
    }
}
