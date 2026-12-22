package com.fittown.backend.ai.dto;

import java.util.List;

/**
 * 위치 비교 리포트 입력.
 * 위치 이름(별칭)과 좌표는 넣지 않는다. AI 에는 "위치 1", "위치 2"로만 알려 주고, 화면에서 별칭을 붙인다.
 *
 * @param weights 사용자가 정한 6개 항목 중요도
 * @param better  총점이 더 높은 쪽 (우리가 계산한 결과. AI 는 이 판단을 따라 설명만 한다)
 */
public record LocationCompareInput(Weights weights, Side a, Side b, Better better) {

    /**
     * @param categories            편의점, 정류장, 병원, 공원, 음식점
     * @param policeCountWithin500m 반경 500m 안 지구대·파출소 수
     * @param safetyGrade           상, 중, 하
     * @param totalScore            중요도로 가중 평균한 총점 (0~100)
     */
    public record Side(List<LocationCategoryResult> categories, int cctvCountWithin500m,
                       int policeCountWithin500m, String safetyGrade, int totalScore) {
    }

    public enum Better { A, B, TIE }
}