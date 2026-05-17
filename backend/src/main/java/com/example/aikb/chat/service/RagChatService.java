package com.example.aikb.chat.service;

import com.example.aikb.chat.api.dto.AskRequest;
import com.example.aikb.chat.api.dto.AskResponse;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

public interface RagChatService {

    AskResponse ask(Long kbId, AskRequest request);

    SseEmitter askStream(Long kbId, AskRequest request);
}
