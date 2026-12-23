package com.fittown.backend.chat.dto;

/** 동과 그 동의 생활 중심 (편의점, 음식점이 모인 곳) */
public record DongCenter(String admCode, String sigunguName, String dongName, double lat, double lng) {
}