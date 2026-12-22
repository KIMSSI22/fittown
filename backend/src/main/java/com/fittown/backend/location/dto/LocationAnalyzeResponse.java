package com.fittown.backend.location.dto;

import java.util.List;

/**
 * 위치 분석 결과.
 *
 * @param categories 편의점, 정류장, 병원, 공원, 음식점 순서 (CCTV 와 경찰은 safety 로 따로)
 * @param totalScore 중요도로 가중 평균한 총점 (0~100)
 */
public record LocationAnalyzeResponse(
        double lat,
        double lng,
        String admCode,
        String dongName,
        List<CategoryAnalysis> categories,
        SafetyResult safety,
        int totalScore) {

    /**
     * @param nearest      가장 가까운 시설 (직선거리 기준). 시설이 없으면 null
     * @param distanceM    가장 가까운 시설까지 거리 (m). 2km 를 넘거나 시설이 없으면 null
     * @param distanceType WALK(TMAP 도보 거리) 또는 STRAIGHT(직선거리로 대신함). 거리가 없으면 null
     * @param overTwoKm    true 면 화면에 "2km 이상"으로 표시
     * @param score        항목 점수 (0~100)
     */
    public record CategoryAnalysis(
            String categoryCode,
            String categoryName,
            int countWithin500m,
            NearestFacility nearest,
            Integer distanceM,
            DistanceType distanceType,
            boolean overTwoKm,
            int score) {
    }

    public record NearestFacility(long id, String name, double lat, double lng) {
    }

    public enum DistanceType { WALK, STRAIGHT }

    /**
     * @param policeCountWithin500m 500m 안 지구대·파출소 수 (안전수준 계산에서 CCTV 3대로 센다)
     * @param grade                 HIGH(상), MID(중), LOW(하)
     */
    public record SafetyResult(int cctvCountWithin500m, int policeCountWithin500m, SafetyGrade grade, int score) {
    }

    public enum SafetyGrade { HIGH, MID, LOW }
}