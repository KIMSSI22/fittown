package com.fittown.backend.auth.dto;

public record LoginResult(LoginResponse body, String refreshToken) {}