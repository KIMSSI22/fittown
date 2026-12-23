package com.fittown.backend.chat.controller;

import com.fittown.backend.chat.dto.ChatRegionResponse;
import com.fittown.backend.chat.dto.ChatRequest;
import com.fittown.backend.chat.dto.ChatResponse;
import com.fittown.backend.chat.repository.ChatRegionRepository;
import com.fittown.backend.chat.service.ChatService;
import com.fittown.backend.common.exception.BusinessException;
import com.fittown.backend.common.exception.ErrorCode;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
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
    private final ChatRegionRepository chatRegionRepository;

    public ChatController(ChatService chatService, ChatRegionRepository chatRegionRepository) {
        this.chatService = chatService;
        this.chatRegionRepository = chatRegionRepository;
    }

    @PostMapping
    public ChatResponse chat(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ChatRequest request) {
        return chatService.answer(Long.parseLong(jwt.getSubject()),
                "ADMIN".equals(jwt.getClaimAsString("role")), request.question());
    }

    /** 답변의 동을 지도에 그릴 때 (AI를 쓰지 않아서 횟수에 넣지 않는다) */
    @GetMapping("/regions/{admCode}")
    public ChatRegionResponse region(@PathVariable String admCode) {
        return chatRegionRepository.find(admCode)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "지역을 찾을 수 없습니다"));
    }
}