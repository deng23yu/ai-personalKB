package com.example.aikb.doc.worker;

import com.example.aikb.doc.mq.DocumentProcessEvent;

public interface DocProcessService {

    void process(DocumentProcessEvent event, String taskType);
}
