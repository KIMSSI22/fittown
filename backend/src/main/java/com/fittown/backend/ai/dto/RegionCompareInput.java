package com.fittown.backend.ai.dto;

import java.util.List;

/**
 * @param regionNameA 예: "대전 서구 둔산1동"
 * @param statsA      A 지역의 카테고리별 통계
 */
public record RegionCompareInput(
        String regionNameA, List<CategoryStat> statsA,
        String regionNameB, List<CategoryStat> statsB) {}