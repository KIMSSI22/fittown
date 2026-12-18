package com.fittown.backend.route.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

/**
 * 길찾기 요청. 출발·도착은 사용자가 지도에서 찍었거나 저장한 위치의 좌표다.
 */
public record RouteSearchRequest(
        @NotNull @DecimalMin("-90") @DecimalMax("90") Double startLat,
        @NotNull @DecimalMin("-180") @DecimalMax("180") Double startLng,
        @NotNull @DecimalMin("-90") @DecimalMax("90") Double endLat,
        @NotNull @DecimalMin("-180") @DecimalMax("180") Double endLng) {

    public LatLng start() {
        return new LatLng(startLat, startLng);
    }

    public LatLng end() {
        return new LatLng(endLat, endLng);
    }
}