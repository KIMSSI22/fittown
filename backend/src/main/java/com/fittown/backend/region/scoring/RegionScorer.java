package com.fittown.backend.region.scoring;

import com.fittown.backend.ai.dto.Weights;
import java.util.Map;
import org.springframework.stereotype.Component;

@Component
public class RegionScorer {

    /**
     * 한 동의 최종 점수 (0~100) = Σ(가중치 × 카테고리 점수) ÷ Σ가중치
     * stats 에 없는 카테고리는 시설 0개로 본다.
     */
    public double score(Map<ScoreCategory, CategoryStat> stats, Weights weights) {
        double weightedSum = 0;
        double weightTotal = 0;
        for (ScoreCategory category : ScoreCategory.values()) {
            int weight = weightOf(category, weights);
            CategoryStat stat = stats.getOrDefault(category, new CategoryStat(0, 0));
            weightedSum += weight * category.score(stat.count(), stat.density());
            weightTotal += weight;
        }
        return weightedSum / weightTotal;
    }

    private int weightOf(ScoreCategory category, Weights w) {
        return switch (category) {
            case CONVENIENCE -> w.convenience();
            case BUS_STOP -> w.busStop();
            case HOSPITAL -> w.hospital();
            case PARK -> w.park();
            case RESTAURANT -> w.restaurant();
            case CCTV -> w.safety();
        };
    }
}