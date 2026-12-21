package com.fittown.backend.auth.dto;

/** 아이디, 닉네임 중복 확인 결과. 문구는 화면에서 만든다 */
public record AvailabilityResponse(boolean available) {}
