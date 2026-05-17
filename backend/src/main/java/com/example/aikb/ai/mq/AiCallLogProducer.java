package com.example.aikb.ai.mq;

import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
public class AiCallLogProducer {

    private static final Logger log = LoggerFactory.getLogger(AiCallLogProducer.class);

    private final RocketMQTemplate rocketMQTemplate;

    public AiCallLogProducer(RocketMQTemplate rocketMQTemplate) {
        this.rocketMQTemplate = rocketMQTemplate;
    }

    public void sendChatCompleted(AiCallLogEvent event) {
        try {
            rocketMQTemplate.convertAndSend(AiLogMqConstant.DESTINATION_CHAT_COMPLETED, event);
        } catch (RuntimeException ex) {
            log.warn("Send AI call log event failed, eventId={}, messageId={}",
                    event == null ? null : event.getEventId(),
                    event == null ? null : event.getMessageId(),
                    ex);
        }
    }
}
