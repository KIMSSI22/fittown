package com.fittown.backend.location.service;

import com.fittown.backend.ai.dto.Weights;
import com.fittown.backend.location.dto.LocationAnalyzeResponse.SafetyGrade;

/**
 * 위치 분석 점수 기준표. 기준을 바꿀 때는 이 파일만 고친다.
 */
public final class LocationScore {

    /** 이 거리를 넘으면 거리를 구하지 않고 "2km 이상"으로 표시 */
    public static final int MAX_DISTANCE_M = 2000;

    /** 500m 안 CCTV 가 이 개수 이상이면 안전수준 상, MID_CCTV 이상이면 중, 그 아래는 하 */
    static final int HIGH_CCTV = 24;
    static final int MID_CCTV = 5;

    /** 500m 안 지구대·파출소 1곳은 CCTV 이 개수만큼으로 센다 */
    static final int POLICE_AS_CCTV = 3;

    /** 중요도를 보내지 않았을 때 (모두 2, 중) */
    public static final Weights DEFAULT_WEIGHTS = new Weights(2, 2, 2, 2, 2, 2);

    private LocationScore() {
    }

    /** 가장 가까운 시설까지 거리 → 항목 점수. 거리가 없으면(2km 초과, 시설 없음) 0 */
    public static int distanceScore(Integer distanceM) {
        if (distanceM == null) return 0;
        if (distanceM <= 100) return 100;
        if (distanceM <= 200) return 80;
        if (distanceM <= 500) return 50;
        if (distanceM <= 1000) return 20;
        return 0;
    }

    /** 안전수준을 정하는 데 쓰는 수 = CCTV 수 + 경찰 수 × POLICE_AS_CCTV */
    public static int effectiveCctv(int cctvCount, int policeCount) {
        return cctvCount + POLICE_AS_CCTV * policeCount;
    }

    /**
     * 500m 안 CCTV 수(경찰은 effectiveCctv 로 환산해서 더한 수) → 안전수준.
     * 기준은 대전 정류장 2,619곳 주변 CCTV 수의 분포 (하위 33% 4개, 상위 34% 24개 이상)로 정했다
     */
    public static SafetyGrade safetyGrade(int cctvCount) {
        if (cctvCount >= HIGH_CCTV) return SafetyGrade.HIGH;
        if (cctvCount >= MID_CCTV) return SafetyGrade.MID;
        return SafetyGrade.LOW;
    }

    public static int safetyScore(SafetyGrade grade) {
        return switch (grade) {
            case HIGH -> 100;
            case MID -> 60;
            case LOW -> 20;
        };
    }

    /**
     * 총점 = Σ(중요도 × 항목 점수) ÷ Σ(중요도 × 100) × 100, 반올림
     */
    public static int totalScore(Weights w, int convenience, int busStop, int hospital,
                                 int park, int restaurant, int safety) {
        int weighted = w.convenience() * convenience + w.busStop() * busStop + w.hospital() * hospital
                + w.park() * park + w.restaurant() * restaurant + w.safety() * safety;
        int weightSum = w.convenience() + w.busStop() + w.hospital()
                + w.park() + w.restaurant() + w.safety();
        return Math.round(weighted / (float) weightSum);
    }

    /** 중요도는 모두 1~3 이어야 한다 */
    public static boolean isValid(Weights w) {
        return inRange(w.convenience()) && inRange(w.busStop()) && inRange(w.hospital())
                && inRange(w.park()) && inRange(w.restaurant()) && inRange(w.safety());
    }

    private static boolean inRange(int v) {
        return v >= 1 && v <= 3;
    }
}