package com.fittown.backend.ai.controller;

import com.fittown.backend.ai.AiService;
import com.fittown.backend.ai.dto.ConditionRequest;
import com.fittown.backend.ai.dto.Weights;
import com.fittown.backend.ai.AiUsageLimiter;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;

@RestController
@RequestMapping("/api/ai")
@SecurityRequirement(name = "bearerAuth") // Swagger에서 Authorize한 토큰을 이 API에 붙인다
public class AiController {

    private final AiService aiService;
    private final AiUsageLimiter usageLimiter;

    public AiController(AiService aiService, AiUsageLimiter usageLimiter) {
        this.aiService = aiService;
        this.usageLimiter = usageLimiter;
    }

    /** 자연어 조건 → 6개 항목 중요도 (llm.enabled=false면 전부 2) */
    @PostMapping("/conditions")
    public Weights parseConditions(@AuthenticationPrincipal Jwt jwt, @Valid @RequestBody ConditionRequest request) {
        usageLimiter.use(Long.parseLong(jwt.getSubject()), "ADMIN".equals(jwt.getClaimAsString("role")));
        return aiService.parseConditions(request.text());
    }
}