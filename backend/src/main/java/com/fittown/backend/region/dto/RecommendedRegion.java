// RecommendedRegion.java
package com.fittown.backend.region.dto;

import com.fasterxml.jackson.annotation.JsonRawValue;

public record RecommendedRegion(
        int rank,
        String admCode,
        String sidoName,
        String sigunguName,
        String dongName,
        int score,
        FacilityCounts facilityCounts,
        CenterPoint center,
        @JsonRawValue String boundary) {}