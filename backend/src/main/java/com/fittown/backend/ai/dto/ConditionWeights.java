package com.fittown.backend.ai.dto;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

/**
 * parseConditions에서 Claude가 채워 줄 답의 모양. SDK가 이 record로 JSON 스키마를 만든다.
 * 설명(description)은 Claude가 읽는 안내문.
 */
public record ConditionWeights(
        @JsonPropertyDescription("편의점 중요도. 1(하), 2(중), 3(상)") int convenience,
        @JsonPropertyDescription("버스 정류장 중요도. 1(하), 2(중), 3(상)") int busStop,
        @JsonPropertyDescription("병원 중요도. 1(하), 2(중), 3(상)") int hospital,
        @JsonPropertyDescription("공원 중요도. 1(하), 2(중), 3(상)") int park,
        @JsonPropertyDescription("음식점 중요도. 1(하), 2(중), 3(상)") int restaurant,
        @JsonPropertyDescription("안전(CCTV) 중요도. 1(하), 2(중), 3(상)") int safety) {

    /** 혹시 범위를 벗어난 값이 와도 1~3으로 맞춰서 Weights로 바꾼다 */
    public Weights toWeights() {
        return new Weights(clamp(convenience), clamp(busStop), clamp(hospital),
                clamp(park), clamp(restaurant), clamp(safety));
    }

    private static int clamp(int v) {
        return Math.max(1, Math.min(3, v));
    }
}