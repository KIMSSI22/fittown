package com.fittown.backend.region.dto;

import com.fasterxml.jackson.annotation.JsonRawValue;

public record SavedRegionResponse(
        String admCode,
        String sidoName,
        String sigunguName,
        String dongName,
        CenterPoint center,
        FacilityCounts facilityCounts,
        @JsonRawValue String boundary) {}