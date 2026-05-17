package com.example.aikb.doc.mq;

import com.example.aikb.doc.worker.DocProcessService;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

@Component
@RocketMQMessageListener(
        topic = DocumentMqConstant.TOPIC_DOC_PROCESS,
        consumerGroup = "ai-kb-doc-process-consumer",
        selectorExpression = DocumentMqConstant.TAG_UPLOADED + " || " + DocumentMqConstant.TAG_REBUILD
)
public class DocumentProcessConsumer implements RocketMQListener<DocumentProcessEvent> {

    private static final Logger log = LoggerFactory.getLogger(DocumentProcessConsumer.class);

    private final DocProcessService docProcessService;

    public DocumentProcessConsumer(DocProcessService docProcessService) {
        this.docProcessService = docProcessService;
    }

    @Override
    public void onMessage(DocumentProcessEvent event) {
        log.info("Received document process event, eventId={}, documentId={}",
                event == null ? null : event.getEventId(),
                event == null ? null : event.getDocumentId());
        docProcessService.process(event, "DOC_PROCESS");
    }
}
