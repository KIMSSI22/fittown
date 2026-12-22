package com.fittown.backend.region.scoring;

import com.fittown.backend.ai.dto.Weights;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class RegionScorer {

    /**
     * 한 동의 최종 점수 (0~100) = Σ(가중치 × 카테고리 점수) ÷ Σ가중치
     * stats 에 없는 카테고리는 시설 0개로 본다. 경찰은 점수 항목이 아니라서 건너뛰고,
     * 안전 점수에 가산점으로만 반영된다.
     */
    public double score(Map<ScoreCategory, CategoryStat> stats, Weights weights) {
        double weightedSum = 0;
        double weightTotal = 0;
        for (ScoreCategory category : ScoreCategory.values()) {
            if (!category.isScored()) {
                continue;
            }
            int weight = weightOf(category, weights);
            weightedSum += weight * categoryScore(category, stats);
            weightTotal += weight;
        }
        return weightedSum / weightTotal;
    }

    /** 안전(CCTV)은 경찰 가산점이 붙은 점수, 나머지는 개수·밀도 점수 */
    private double categoryScore(ScoreCategory category, Map<ScoreCategory, CategoryStat> stats) {
        if (category == ScoreCategory.CCTV) {
            return SafetyScore.score(stats);
        }
        CategoryStat stat = stats.getOrDefault(category, new CategoryStat(0, 0));
        return category.score(stat.count(), stat.density());
    }

    private int weightOf(ScoreCategory category, Weights w) {
        return switch (category) {
            case CONVENIENCE -> w.convenience();
            case BUS_STOP -> w.busStop();
            case HOSPITAL -> w.hospital();
            case PARK -> w.park();
            case RESTAURANT -> w.restaurant();
            case CCTV -> w.safety();
            case POLICE -> throw new IllegalArgumentException("점수 항목이 아닙니다: " + category);
        };
    }
}