package com.fittown.backend.ai.dto;

/**
 * @param countWithin500m 반경 500m(직선) 안의 시설 수
 * @param walkDistanceM   가장 가까운 시설까지 도보 거리(m). TMAP 한도 초과 등으로 못 구하면 null
 */
public record LocationCategoryResult(
        String categoryCode, String categoryName, int countWithin500m, Integer walkDistanceM) {}