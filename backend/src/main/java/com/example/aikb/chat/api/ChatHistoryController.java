package com.example.aikb.chat.api;

import com.example.aikb.chat.api.dto.ChatMessageResponse;
import com.example.aikb.chat.api.dto.ChatQueryRequest;
import com.example.aikb.chat.api.dto.ChatSessionResponse;
import com.example.aikb.chat.service.ChatHistoryService;
import com.example.aikb.common.api.ApiResponse;
import com.example.aikb.common.api.PageRequest;
import com.example.aikb.common.api.PageResponse;
import jakarta.validation.Valid;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@Validated
@RestController
@RequestMapping("/api/chats")
public class ChatHistoryController {

    private final ChatHistoryService chatHistoryService;

    public ChatHistoryController(ChatHistoryService chatHistoryService) {
        this.chatHistoryService = chatHistoryService;
    }

    @GetMapping
    public ApiResponse<PageResponse<ChatSessionResponse>> listSessions(
            @Valid @ModelAttribute ChatQueryRequest request) {
        return ApiResponse.success(chatHistoryService.listSessions(request));
    }

    @GetMapping("/{sessionId}/messages")
    public ApiResponse<PageResponse<ChatMessageResponse>> listMessages(
            @PathVariable Long sessionId,
            @Valid @ModelAttribute PageRequest request) {
        return ApiResponse.success(chatHistoryService.listMessages(sessionId, request));
    }

    @DeleteMapping("/{sessionId}")
    public ApiResponse<Boolean> deleteSession(@PathVariable Long sessionId) {
        return ApiResponse.success(chatHistoryService.deleteSession(sessionId));
    }
}
