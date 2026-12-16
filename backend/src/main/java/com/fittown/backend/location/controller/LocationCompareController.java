package com.fittown.backend.location.controller;

import com.fittown.backend.location.dto.LocationCompareRequest;
import com.fittown.backend.location.dto.LocationCompareResponse;
import com.fittown.backend.location.service.LocationCompareService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 저장된 위치 두 곳 비교 (AI 설명 포함). /api/users/** 아래라서 SecurityConfig 수정 없이 로그인 필수 */
@RestController
@RequestMapping("/api/users/me/locations")
@SecurityRequirement(name = "bearerAuth")
public class LocationCompareController {

    private final LocationCompareService locationCompareService;

    public LocationCompareController(LocationCompareService locationCompareService) {
        this.locationCompareService = locationCompareService;
    }

    @PostMapping("/compare")
    public LocationCompareResponse compare(@AuthenticationPrincipal Jwt jwt,
                                           @Valid @RequestBody LocationCompareRequest request) {
        return locationCompareService.compare(Long.parseLong(jwt.getSubject()), request);
    }
}