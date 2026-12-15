package com.fittown.backend.auth.dto;

public record MeResponse(
        long id,
        String loginId,        // 소셜 전용 계정은 null
        String nickname,
        String email,          // 없으면 null
        String role,           // USER 또는 ADMIN
        boolean hasPassword    // false 면 소셜 전용 계정이라 비밀번호 변경 메뉴를 숨긴다
) {}