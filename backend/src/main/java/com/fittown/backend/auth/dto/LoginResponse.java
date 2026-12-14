package com.fittown.backend.auth.dto;

public record LoginResponse(String accessToken, String tokenType, long expiresIn) {}