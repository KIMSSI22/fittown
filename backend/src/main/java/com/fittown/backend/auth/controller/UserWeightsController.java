package com.fittown.backend.auth.controller;

import com.fittown.backend.ai.dto.Weights;
import com.fittown.backend.auth.service.UserWeightsService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** 내 가중치 (로그인 필요) */
@RestController
@RequestMapping("/api/users/me/weights")
@Tag(name = "내 가중치")
@SecurityRequirement(name = "bearerAuth")
public class UserWeightsController {

    private final UserWeightsService service;

    public UserWeightsController(UserWeightsService service) {
        this.service = service;
    }

    /** 저장한 가중치. 저장한 적이 없으면 204(본문 없음) */
    @GetMapping
    public ResponseEntity<Weights> get(@AuthenticationPrincipal Jwt jwt) {
        return service.get(Long.valueOf(jwt.getSubject()))
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    /** 저장(덮어쓰기) */
    @PutMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void save(@AuthenticationPrincipal Jwt jwt, @RequestBody Weights weights) {
        service.save(Long.valueOf(jwt.getSubject()), weights);
    }
}