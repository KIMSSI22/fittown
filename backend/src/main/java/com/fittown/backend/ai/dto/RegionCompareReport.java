package com.fittown.backend.ai.dto;

import com.fasterxml.jackson.annotation.JsonPropertyDescription;

/**
 * generateRegionCompareReport 에서 Claude 가 채워 줄 답의 모양. 화면의 비교 팝업에 보여 주고,
 * compare_report_cache.report 에는 이 값을 JSON 문자열로 저장한다.
 */
public record RegionCompareReport(
        @JsonPropertyDescription("지역 1의 강점과 약점. 2~3문장, 존댓말") String summaryA,
        @JsonPropertyDescription("지역 2의 강점과 약점. 2~3문장, 존댓말") String summaryB,
        @JsonPropertyDescription("두 지역을 비교한 결론. 1~2문장, 존댓말") String conclusion) {}