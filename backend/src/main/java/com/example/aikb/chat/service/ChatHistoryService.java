package com.example.aikb.chat.service;

import com.example.aikb.chat.api.dto.ChatMessageResponse;
import com.example.aikb.chat.api.dto.ChatQueryRequest;
import com.example.aikb.chat.api.dto.ChatSessionResponse;
import com.example.aikb.common.api.PageRequest;
import com.example.aikb.common.api.PageResponse;

public interface ChatHistoryService {

    PageResponse<ChatSessionResponse> listSessions(ChatQueryRequest request);

    PageResponse<ChatMessageResponse> listMessages(Long sessionId, PageRequest request);

    boolean deleteSession(Long sessionId);
}
