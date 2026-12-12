package com.fittown.backend.ai.dto;

import java.util.List;

/**
 * @param labelA 위치 이름. 저장된 위치면 별칭(예: "회사 근처"), 방금 분석한 위치면 "현재 위치"
 */
public record LocationCompareInput(
        String labelA, List<LocationCategoryResult> resultsA,
        String labelB, List<LocationCategoryResult> resultsB) {}