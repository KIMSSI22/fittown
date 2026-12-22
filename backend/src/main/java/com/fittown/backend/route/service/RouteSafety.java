package com.fittown.backend.route.service;

import com.fittown.backend.region.scoring.SafetyScore;

/**
 * 경로 안전 점수 (0~100).
 * - CCTV 밀도 70%: 100m 마다 CCTV 1대 이상이면 만점
 * - 큰길 비율 30%: 차도와 인도가 나뉜 큰길로 걷는 비율
 * - 지하보도 1곳마다 10점 감점 (어둡고 사람이 적은 구간)
 * - 경로 200m 안의 경찰은 가산점 (규칙은 동 단위 안전 점수와 같다. SafetyScore.policeBonus)
 */
public final class RouteSafety {

    static final double FULL_CCTV_PER_100M = 1.0;
    static final double CCTV_WEIGHT = 0.7;
    static final double MAIN_ROAD_WEIGHT = 0.3;
    static final int UNDERPASS_PENALTY = 10;
    static final int MAX_SCORE = 100;

    private RouteSafety() {
    }

    public static int score(int distanceM, int cctvCount, int mainRoadM, int underpassCount) {
        if (distanceM <= 0) {
            return 0;
        }
        double cctvPer100m = cctvCount * 100.0 / distanceM;
        double cctvPart = Math.min(1.0, cctvPer100m / FULL_CCTV_PER_100M);
        double mainRoadPart = Math.min(1.0, (double) mainRoadM / distanceM);

        double score = 100 * (CCTV_WEIGHT * cctvPart + MAIN_ROAD_WEIGHT * mainRoadPart)
                - UNDERPASS_PENALTY * underpassCount;
        return (int) Math.round(Math.max(0, Math.min(100, score)));
    }

    /** score() 로 구한 점수에 경찰 가산점을 더한다. 상한 100 */
    public static int addPolice(int score, int policeCount) {
        return Math.min(MAX_SCORE, score + SafetyScore.policeBonus(policeCount));
    }
}