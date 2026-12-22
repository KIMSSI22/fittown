package com.fittown.backend.region.dto;

import com.fittown.backend.ai.dto.RegionCompareReport;
import java.util.List;

/**
 * 지역 비교 결과. 점수는 화면에 보이는 정수 기준이고, 더 나은 쪽 판단도 이 정수로 한다.
 *
 * @param better 총점이 더 높은 쪽. 같으면 TIE (총점은 중요도를 모두 같게 둔 값)
 * @param report AI 설명. summaryA 는 a, summaryB 는 b 에 대한 것
 */
public record RegionCompareResponse(Better better, Item a, Item b, RegionCompareReport report) {

    public enum Better { A, B, TIE }

    public enum Grade { HIGH, MID, LOW }

    /** @param categories 편의점, 정류장, 병원, 공원, 음식점 (안전은 safety에 따로) */
    public record Item(String admCode, String sidoName, String sigunguName, String dongName,
                       int totalScore, List<CategoryResult> categories, Safety safety) {}

    /** @param score 항목 점수 0~100 (개수 50 + 밀도 50) */
    public record CategoryResult(String categoryCode, String categoryName, int count,
                                 double densityPerKm2, int score) {}

    /**
     * @param score       안전 점수 0~100 = CCTV 점수 + 경찰 가산점(상한 100). 상 60 이상, 중 30 이상, 하 30 미만
     * @param policeCount 동 안의 지구대·파출소 수
     */
    public record Safety(Grade grade, int score, int cctvCount, double densityPerKm2, int policeCount) {}
}