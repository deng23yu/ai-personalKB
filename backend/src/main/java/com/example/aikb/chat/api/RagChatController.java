package com.example.aikb.chat.api;

import com.example.aikb.chat.api.dto.AskRequest;
import com.example.aikb.chat.api.dto.AskResponse;
import com.example.aikb.chat.service.RagChatService;
import com.example.aikb.common.api.ApiResponse;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

@RestController
@RequestMapping("/api/kbs/{kbId}/chat")
public class RagChatController {

    private final RagChatService ragChatService;

    public RagChatController(RagChatService ragChatService) {
        this.ragChatService = ragChatService;
    }

    @PostMapping("/ask")
    public ApiResponse<AskResponse> ask(@PathVariable Long kbId, @Valid @RequestBody AskRequest request) {
        return ApiResponse.success(ragChatService.ask(kbId, request));
    }

    @PostMapping(value = "/ask/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter askStream(@PathVariable Long kbId, @Valid @RequestBody AskRequest request) {
        return ragChatService.askStream(kbId, request);
    }
}
