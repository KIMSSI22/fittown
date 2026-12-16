package com.fittown.backend.region.dto;

import com.fittown.backend.region.scoring.CategoryStat;
import com.fittown.backend.region.scoring.ScoreCategory;
import java.util.Map;

public record ScoredRegion(
        String admCode,
        String sigunguName,
        String dongName,
        double score,
        Map<ScoreCategory, CategoryStat> stats) {}