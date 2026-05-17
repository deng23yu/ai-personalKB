package com.example.aikb.chat.service.impl;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.aikb.chat.api.dto.ChatMessageResponse;
import com.example.aikb.chat.api.dto.ChatQueryRequest;
import com.example.aikb.chat.api.dto.ChatSessionResponse;
import com.example.aikb.chat.domain.ChatMessage;
import com.example.aikb.chat.domain.ChatSession;
import com.example.aikb.chat.domain.ChatSessionStatus;
import com.example.aikb.chat.mapper.ChatMessageMapper;
import com.example.aikb.chat.mapper.ChatSessionMapper;
import com.example.aikb.chat.service.ChatHistoryService;
import com.example.aikb.common.api.PageRequest;
import com.example.aikb.common.api.PageResponse;
import com.example.aikb.common.exception.BusinessException;
import com.example.aikb.common.exception.ErrorCode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ChatHistoryServiceImpl implements ChatHistoryService {

    private final ChatSessionMapper chatSessionMapper;
    private final ChatMessageMapper chatMessageMapper;
    private final ObjectMapper objectMapper;

    public ChatHistoryServiceImpl(ChatSessionMapper chatSessionMapper,
            ChatMessageMapper chatMessageMapper,
            ObjectMapper objectMapper) {
        this.chatSessionMapper = chatSessionMapper;
        this.chatMessageMapper = chatMessageMapper;
        this.objectMapper = objectMapper;
    }

    @Override
    public PageResponse<ChatSessionResponse> listSessions(ChatQueryRequest request) {
        Long userId = StpUtil.getLoginIdAsLong();
        Page<ChatSession> page = chatSessionMapper.selectPage(
                new Page<>(request.getPageNo(), request.getPageSize()),
                new LambdaQueryWrapper<ChatSession>()
                        .eq(ChatSession::getUserId, userId)
                        .eq(request.getKnowledgeBaseId() != null, ChatSession::getKnowledgeBaseId,
                                request.getKnowledgeBaseId())
                        .eq(ChatSession::getStatus, ChatSessionStatus.NORMAL)
                        .orderByDesc(ChatSession::getUpdatedAt)
        );
        List<ChatSessionResponse> items = page.getRecords().stream()
                .map(ChatSessionResponse::from)
                .toList();
        return PageResponse.of(page.getCurrent(), page.getSize(), page.getTotal(), items);
    }

    @Override
    public PageResponse<ChatMessageResponse> listMessages(Long sessionId, PageRequest request) {
        ChatSession session = requireOwnedSession(sessionId);
        Page<ChatMessage> page = chatMessageMapper.selectPage(
                new Page<>(request.getPageNo(), request.getPageSize()),
                new LambdaQueryWrapper<ChatMessage>()
                        .eq(ChatMessage::getUserId, session.getUserId())
                        .eq(ChatMessage::getSessionId, session.getId())
                        .orderByAsc(ChatMessage::getCreatedAt)
        );
        List<ChatMessageResponse> items = page.getRecords().stream()
                .map(message -> ChatMessageResponse.from(message, objectMapper))
                .toList();
        return PageResponse.of(page.getCurrent(), page.getSize(), page.getTotal(), items);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public boolean deleteSession(Long sessionId) {
        ChatSession session = requireOwnedSession(sessionId);
        chatSessionMapper.update(null, new LambdaUpdateWrapper<ChatSession>()
                .eq(ChatSession::getId, session.getId())
                .set(ChatSession::getDeleted, 1)
                .set(ChatSession::getUpdatedAt, LocalDateTime.now()));
        chatMessageMapper.update(null, new LambdaUpdateWrapper<ChatMessage>()
                .eq(ChatMessage::getSessionId, session.getId())
                .set(ChatMessage::getDeleted, 1)
                .set(ChatMessage::getUpdatedAt, LocalDateTime.now()));
        return true;
    }

    private ChatSession requireOwnedSession(Long sessionId) {
        Long userId = StpUtil.getLoginIdAsLong();
        ChatSession session = chatSessionMapper.selectOne(new LambdaQueryWrapper<ChatSession>()
                .eq(ChatSession::getId, sessionId)
                .eq(ChatSession::getUserId, userId)
                .eq(ChatSession::getStatus, ChatSessionStatus.NORMAL)
                .last("LIMIT 1"));
        if (session == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "Chat session not found");
        }
        return session;
    }
}
