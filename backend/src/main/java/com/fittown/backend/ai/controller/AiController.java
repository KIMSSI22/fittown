package com.fittown.backend.ai.controller;

import com.fittown.backend.ai.AiService;
import com.fittown.backend.ai.dto.ConditionRequest;
import com.fittown.backend.ai.dto.Weights;
import jakarta.validation.Valid;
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

    public AiController(AiService aiService) {
        this.aiService = aiService;
    }

    /** 자연어 조건 → 6개 항목 중요도 (llm.enabled=false면 전부 2) */
    @PostMapping("/conditions")
    public Weights parseConditions(@Valid @RequestBody ConditionRequest request) {
        return aiService.parseConditions(request.text());
    }
}