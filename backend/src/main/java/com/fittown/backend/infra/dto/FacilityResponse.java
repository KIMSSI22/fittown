package com.fittown.backend.infra.dto;

public record FacilityResponse(
        long id,
        String categoryCode,
        String name,
        String address,   // 정류장은 원본에 주소가 없어 null
        double lat,
        double lng
) {}