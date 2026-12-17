package com.fittown.backend.ai.dto;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

/**
 * generateLocationCompareReport 에서 Claude 가 채워 줄 답의 모양. 화면의 비교 팝업에 그대로 보여 준다.
 * 저장하지 않는다.
 */
public record LocationCompareReport(
        @JsonPropertyDescription("위치 1의 강점과 약점. 2~3문장, 존댓말") String summaryA,
        @JsonPropertyDescription("위치 2의 강점과 약점. 2~3문장, 존댓말") String summaryB,
        @JsonPropertyDescription("사용자의 중요도로 볼 때 어느 위치가 더 맞는지. 1~2문장, 존댓말") String conclusion) {}