package com.fittown.backend.ai.dto;

import java.util.List;

/**
 * 지역 비교 리포트 입력. 우리 DB 통계와 우리가 계산한 점수만 담는다.
 *
 * @param weights     사용자가 정한 6개 항목 중요도. 총점은 이 값으로 가중 평균한 것이다
 * @param regionNameA 예: "대전 서구 둔산1동"
 * @param better      총점이 더 높은 쪽 (우리가 계산한 결과. AI 는 이 판단을 따라 설명만 한다)
 */
public record RegionCompareInput(
        Weights weights,
        String regionNameA, Side a,
        String regionNameB, Side b,
        Better better) {

    /** @param categories 편의점, 정류장, 병원, 공원, 음식점 */
    public record Side(List<Category> categories, Safety safety, int totalScore) {}

    /**
     * @param densityPerKm2 1km²당 시설 수
     * @param score         항목 점수 0~100 (중요도와 무관)
     */
    public record Category(String categoryName, int count, double densityPerKm2, int score) {}

    /**
     * @param grade       상, 중, 하
     * @param score       안전 점수 0~100. CCTV 점수에 경찰 가산점을 더한 값
     * @param policeCount 동 안의 지구대·파출소 수
     */
    public record Safety(String grade, int cctvCount, double densityPerKm2, int score, int policeCount) {}

    public enum Better { A, B, TIE }
}