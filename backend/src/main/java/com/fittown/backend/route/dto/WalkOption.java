package com.fittown.backend.route.dto;

/**
 * TMAP 보행자 경로 탐색 옵션 (searchOption).
 * 길찾기는 네 옵션을 모두 후보로 받아서 안전 점수로 "안전 우선"을 고른다.
 */
public enum WalkOption {
    RECOMMEND("0"),   // 추천 (안전 우선 후보)
    MAIN_ROAD("4"),   // 추천 + 대로 우선 ("큰 길 우선" 카드, 안전 우선 후보)
    SHORTEST("10"),   // 최단 ("거리 우선" 카드, 위치 분석 도보 거리)
    NO_STAIRS("30");  // 최단 + 계단 제외 (안전 우선 후보)

    private final String code;

    WalkOption(String code) {
        this.code = code;
    }

    public String code() {
        return code;
    }
}