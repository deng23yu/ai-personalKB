package com.example.aikb.doc.mq;

import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.stereotype.Component;

@Component
public class DocumentProcessProducer {

    private final RocketMQTemplate rocketMQTemplate;

    public DocumentProcessProducer(RocketMQTemplate rocketMQTemplate) {
        this.rocketMQTemplate = rocketMQTemplate;
    }

    public void sendUploaded(DocumentProcessEvent event) {
        rocketMQTemplate.convertAndSend(DocumentMqConstant.DESTINATION_UPLOADED, event);
    }

    public void sendRebuild(DocumentProcessEvent event) {
        rocketMQTemplate.convertAndSend(DocumentMqConstant.DESTINATION_REBUILD, event);
    }
}
