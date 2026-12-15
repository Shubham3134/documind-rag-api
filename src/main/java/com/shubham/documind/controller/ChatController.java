package com.shubham.documind.controller;

import com.shubham.documind.dto.ChatRequest;
import com.shubham.documind.dto.ChatResponse;
import com.shubham.documind.service.RagChatService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/chat")
@Tag(name = "Chat", description = "Ask questions about your documents")
public class ChatController {

    private final RagChatService ragChatService;

    public ChatController(RagChatService ragChatService) {
        this.ragChatService = ragChatService;
    }

    @PostMapping
    @Operation(summary = "Ask a question; the answer is grounded in the uploaded documents")
    public ChatResponse ask(@Valid @RequestBody ChatRequest request) {
        return ragChatService.ask(request.question(), request.topK());
    }
}
