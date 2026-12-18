package com.fittown.backend.region.dto;

import com.fittown.backend.ai.dto.Weights;
import jakarta.validation.constraints.NotBlank;

/**
 * 저장된 지역 두 곳 비교. admCode는 내 저장 목록에 있는 행정동 코드
 *
 * @param weights 6개 항목 중요도(1~3). 보내지 않으면 모두 2
 */
public record RegionCompareRequest(@NotBlank String admCodeA, @NotBlank String admCodeB, Weights weights) {}