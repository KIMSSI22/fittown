package com.fittown.backend.chat.controller;

import com.fittown.backend.chat.dto.ChatRequest;
import com.fittown.backend.chat.dto.ChatResponse;
import com.fittown.backend.chat.service.ChatService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 챗봇. /api/ai/ 아래라서 SecurityConfig 수정 없이 로그인 필수 */
@RestController
@RequestMapping("/api/ai/chat")
@SecurityRequirement(name = "bearerAuth")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping
    public ChatResponse chat(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ChatRequest request) {
        return chatService.answer(Long.parseLong(jwt.getSubject()),
                "ADMIN".equals(jwt.getClaimAsString("role")), request.question());
    }
}