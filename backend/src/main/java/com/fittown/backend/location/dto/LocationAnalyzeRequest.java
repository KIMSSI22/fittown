package com.fittown.backend.location.dto;

import com.fittown.backend.ai.dto.Weights;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;

/**
 * @param weights 6개 항목 중요도 (1 하, 2 중, 3 상). 보내지 않으면 모두 2.
 *                로그인 기능이 생기면 user_weights 에서 꺼내도록 바꿀 수 있다
 */
public record LocationAnalyzeRequest(
        @NotNull @DecimalMin("-90") @DecimalMax("90") Double lat,
        @NotNull @DecimalMin("-180") @DecimalMax("180") Double lng,
        Weights weights) {
}
