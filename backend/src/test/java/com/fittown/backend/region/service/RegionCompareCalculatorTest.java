package com.fittown.backend.region.service;

import static org.junit.jupiter.api.Assertions.assertEquals;

import com.fittown.backend.ai.dto.Weights;
import com.fittown.backend.region.dto.RegionCompareResponse.Better;
import com.fittown.backend.region.dto.RegionCompareResponse.Grade;
import com.fittown.backend.region.dto.RegionCompareResponse.Item;
import com.fittown.backend.region.scoring.CategoryStat;
import com.fittown.backend.region.scoring.RegionScorer;
import com.fittown.backend.region.scoring.ScoreCategory;
import com.fittown.backend.ai.dto.Weights;
import java.util.Map;
import org.junit.jupiter.api.Test;

class RegionCompareCalculatorTest {

    private final RegionCompareCalculator calculator = new RegionCompareCalculator(new RegionScorer());
    private static final Weights DEFAULT = RegionCompareCalculator.DEFAULT_WEIGHTS;

    private Item item(Map<ScoreCategory, CategoryStat> stats) {
        return item(stats, DEFAULT);
    }

    private Item item(Map<ScoreCategory, CategoryStat> stats, Weights weights) {
        return calculator.toItem("3017051000", "대전", "서구", "탄방동", stats, weights);
    }

    @Test
    void 안전등급_경계값() {
        assertEquals(Grade.HIGH, RegionCompareCalculator.gradeOf(60));
        assertEquals(Grade.MID, RegionCompareCalculator.gradeOf(59));
        assertEquals(Grade.MID, RegionCompareCalculator.gradeOf(30));
        assertEquals(Grade.LOW, RegionCompareCalculator.gradeOf(29));
    }

    @Test
    void 더_나은_쪽() {
        assertEquals(Better.A, RegionCompareCalculator.better(80, 70));
        assertEquals(Better.B, RegionCompareCalculator.better(70, 80));
        assertEquals(Better.TIE, RegionCompareCalculator.better(70, 70));
    }

    @Test
    void 통계가_없으면_모두_0점_안전은_하() {
        Item result = item(Map.of());

        assertEquals(0, result.totalScore());
        assertEquals(5, result.categories().size());
        assertEquals(Grade.LOW, result.safety().grade());
        assertEquals(0, result.safety().cctvCount());
    }

    @Test
    void 기준값에_도달하면_항목_만점() {
        Item result = item(Map.of(ScoreCategory.CONVENIENCE, new CategoryStat(35, 22)));

        assertEquals("CONVENIENCE", result.categories().get(0).categoryCode());
        assertEquals(100, result.categories().get(0).score());
        // 총점 = 100 / 6 (나머지 항목 0점, 중요도 같음) = 16.7 → 17
        assertEquals(17, result.totalScore());
    }

    @Test
    void 항목_순서는_편의점_정류장_병원_공원_음식점() {
        Item result = item(Map.of());

        assertEquals("CONVENIENCE", result.categories().get(0).categoryCode());
        assertEquals("BUS_STOP", result.categories().get(1).categoryCode());
        assertEquals("HOSPITAL", result.categories().get(2).categoryCode());
        assertEquals("PARK", result.categories().get(3).categoryCode());
        assertEquals("RESTAURANT", result.categories().get(4).categoryCode());
    }

    @Test
    void CCTV는_안전에_담기고_밀도는_소수_첫째자리() {
        Item result = item(Map.of(ScoreCategory.CCTV, new CategoryStat(100, 75.46)));

        assertEquals(100, result.safety().cctvCount());
        assertEquals(75.5, result.safety().densityPerKm2());
        assertEquals(100, result.safety().score());
        assertEquals(Grade.HIGH, result.safety().grade());
    }

    @Test
    void 중요도가_높은_항목이_총점에_더_크게_반영된다() {
        Map<ScoreCategory, CategoryStat> stats = Map.of(ScoreCategory.CONVENIENCE, new CategoryStat(35, 22));

        // 편의점 100점, 나머지 0점. 중요도 (3,1,1,1,1,1) → 300 / 8 = 37.5 → 38
        Item result = item(stats, new Weights(3, 1, 1, 1, 1, 1));

        assertEquals(38, result.totalScore());
        assertEquals(100, result.categories().get(0).score()); // 항목 점수는 중요도와 무관
    }

    @Test
    void 기본_중요도_판별() {
        assertEquals(true, RegionCompareCalculator.isDefault(new Weights(2, 2, 2, 2, 2, 2)));
        assertEquals(false, RegionCompareCalculator.isDefault(new Weights(3, 2, 2, 2, 2, 2)));
    }
}