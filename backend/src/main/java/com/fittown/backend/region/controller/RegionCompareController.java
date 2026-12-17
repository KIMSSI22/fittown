package com.fittown.backend.region.controller;

import com.fittown.backend.region.dto.RegionCompareRequest;
import com.fittown.backend.region.dto.RegionCompareResponse;
import com.fittown.backend.region.service.RegionCompareService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 저장된 지역 두 곳 비교. /api/saved-regions/** 는 SecurityConfig에서 이미 로그인 필수 */
@RestController
@RequestMapping("/api/saved-regions")
@SecurityRequirement(name = "bearerAuth")
public class RegionCompareController {

    private final RegionCompareService service;

    public RegionCompareController(RegionCompareService service) {
        this.service = service;
    }

    @PostMapping("/compare")
    public RegionCompareResponse compare(@AuthenticationPrincipal Jwt jwt,
                                         @Valid @RequestBody RegionCompareRequest request) {
        return service.compare(Long.valueOf(jwt.getSubject()), request);
    }
}