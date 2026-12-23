package com.fittown.backend.chat.dto;

import com.fasterxml.jackson.annotation.JsonRawValue;
import com.fittown.backend.region.dto.CenterPoint;
import com.fittown.backend.region.dto.FacilityCounts;

/** 챗봇이 추천한 동을 지도에 그릴 때 필요한 정보 */
public record ChatRegionResponse(
        String admCode,
        String sidoName,
        String sigunguName,
        String dongName,
        CenterPoint center,
        FacilityCounts facilityCounts,
        @JsonRawValue String boundary) {
}