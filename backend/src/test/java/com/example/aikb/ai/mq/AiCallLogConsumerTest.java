package com.example.aikb.ai.mq;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.aikb.admin.domain.AiCallLog;
import com.example.aikb.admin.mapper.AiCallLogMapper;
import java.time.LocalDateTime;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.dao.DuplicateKeyException;

@ExtendWith(MockitoExtension.class)
class AiCallLogConsumerTest {

    @Mock
    private AiCallLogMapper aiCallLogMapper;

    @Test
    void onMessageShouldInsertValidEvent() {
        AiCallLogConsumer consumer = new AiCallLogConsumer(aiCallLogMapper);
        AiCallLogEvent event = event();

        consumer.onMessage(event);

        ArgumentCaptor<AiCallLog> captor = ArgumentCaptor.forClass(AiCallLog.class);
        verify(aiCallLogMapper).insert(captor.capture());
        AiCallLog log = captor.getValue();
        assertThat(log.getEventId()).isEqualTo("event-1");
        assertThat(log.getUserId()).isEqualTo(1L);
        assertThat(log.getKnowledgeBaseId()).isEqualTo(2L);
        assertThat(log.getSessionId()).isEqualTo(3L);
        assertThat(log.getMessageId()).isEqualTo(4L);
        assertThat(log.getTotalTokens()).isEqualTo(18);
        assertThat(log.getCreatedAt()).isEqualTo(event.getOccurredAt());
    }

    @Test
    void onMessageShouldSkipInvalidEvent() {
        AiCallLogConsumer consumer = new AiCallLogConsumer(aiCallLogMapper);

        consumer.onMessage(new AiCallLogEvent());

        verify(aiCallLogMapper, never()).insert(any(AiCallLog.class));
    }

    @Test
    void onMessageShouldIgnoreDuplicateEvent() {
        AiCallLogConsumer consumer = new AiCallLogConsumer(aiCallLogMapper);
        when(aiCallLogMapper.insert(any(AiCallLog.class))).thenThrow(new DuplicateKeyException("duplicated"));

        consumer.onMessage(event());

        verify(aiCallLogMapper).insert(any(AiCallLog.class));
    }

    private AiCallLogEvent event() {
        AiCallLogEvent event = new AiCallLogEvent();
        event.setEventId("event-1");
        event.setUserId(1L);
        event.setKnowledgeBaseId(2L);
        event.setSessionId(3L);
        event.setMessageId(4L);
        event.setCallType("CHAT");
        event.setProvider("mock");
        event.setModelName("mock-model");
        event.setPromptTokens(8);
        event.setCompletionTokens(10);
        event.setTotalTokens(18);
        event.setLatencyMs(123);
        event.setSuccess(1);
        event.setOccurredAt(LocalDateTime.of(2026, 5, 16, 12, 30));
        return event;
    }
}
