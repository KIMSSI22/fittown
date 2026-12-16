package com.fittown.backend.location.dto;

import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/**
 * 위치 저장 요청
 * @param alias 사용자가 직접 입력한 이름 (예: 자취방 후보 1). 카카오 장소명을 자동으로 넣지 않는다
 * @param lat   사용자가 지도를 눌러 찍은 핀의 좌표 (검색 결과 좌표를 그대로 보내지 않는다)
 */
public record SavedLocationRequest(
        @NotBlank @Size(max = 50) String alias,
        @NotNull @DecimalMin("-90") @DecimalMax("90") Double lat,
        @NotNull @DecimalMin("-180") @DecimalMax("180") Double lng) {
}