package com.fittown.backend.ai.dto;

/**
 * 위치 비교 프롬프트에 넣는 항목 하나. 우리 DB 통계와 우리가 계산한 점수만 담는다.
 *
 * @param categoryName    화면 이름 (예: 편의점)
 * @param countWithin500m 반경 500m(직선) 안의 시설 수
 * @param distanceM       가장 가까운 시설까지 거리(m). 2km 를 넘거나 시설이 없으면 null
 * @param score           항목 점수 (0~100)
 */
public record LocationCategoryResult(String categoryName, int countWithin500m, Integer distanceM, int score) {}