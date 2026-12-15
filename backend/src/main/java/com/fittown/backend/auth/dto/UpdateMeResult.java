package com.fittown.backend.auth.dto;

public record UpdateMeResult(MeResponse body, String refreshToken) {}   // refreshToken 은 비밀번호를 바꿨을 때만 값이 있음