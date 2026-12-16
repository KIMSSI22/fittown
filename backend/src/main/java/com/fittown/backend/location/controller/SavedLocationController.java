package com.fittown.backend.location.controller;

import com.fittown.backend.location.dto.SavedLocationRequest;
import com.fittown.backend.location.dto.SavedLocationResponse;
import com.fittown.backend.location.service.SavedLocationService;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** 내 저장 위치. /api/users/** 아래라서 SecurityConfig 수정 없이 로그인 필수 */
@RestController
@RequestMapping("/api/users/me/locations")
@SecurityRequirement(name = "bearerAuth")
public class SavedLocationController {

    private final SavedLocationService savedLocationService;

    public SavedLocationController(SavedLocationService savedLocationService) {
        this.savedLocationService = savedLocationService;
    }

    @PostMapping
    public ResponseEntity<SavedLocationResponse> save(@AuthenticationPrincipal Jwt jwt,
                                                      @Valid @RequestBody SavedLocationRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(savedLocationService.save(userId(jwt), request));
    }

    @GetMapping
    public List<SavedLocationResponse> findAll(@AuthenticationPrincipal Jwt jwt) {
        return savedLocationService.findAll(userId(jwt));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> delete(@AuthenticationPrincipal Jwt jwt, @PathVariable long id) {
        savedLocationService.delete(userId(jwt), id);
        return ResponseEntity.noContent().build();
    }

    private static long userId(Jwt jwt) {
        return Long.parseLong(jwt.getSubject());
    }
}