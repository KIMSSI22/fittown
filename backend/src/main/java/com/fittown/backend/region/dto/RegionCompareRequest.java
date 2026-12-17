package com.fittown.backend.region.dto;

import jakarta.validation.constraints.NotBlank;

/** 저장된 지역 두 곳 비교. admCode는 내 저장 목록에 있는 행정동 코드 */
public record RegionCompareRequest(@NotBlank String admCodeA, @NotBlank String admCodeB) {}