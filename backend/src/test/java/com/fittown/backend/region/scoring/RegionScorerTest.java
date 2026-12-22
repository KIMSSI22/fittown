package com.fittown.backend.region.scoring;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import com.fittown.backend.ai.dto.Weights;
import java.util.EnumMap;
import java.util.Map;
import org.junit.jupiter.api.Test;

class RegionScorerTest {

    private final RegionScorer scorer = new RegionScorer();
    private static final Weights DEFAULT = new Weights(2, 2, 2, 2, 2, 2);   // 중(2) 6개

    private Map<ScoreCategory, CategoryStat> allAtCap() {
        Map<ScoreCategory, CategoryStat> m = new EnumMap<>(ScoreCategory.class);
        m.put(ScoreCategory.CONVENIENCE, new CategoryStat(35, 22));
        m.put(ScoreCategory.BUS_STOP, new CategoryStat(70, 20));
        m.put(ScoreCategory.HOSPITAL, new CategoryStat(55, 35));
        m.put(ScoreCategory.PARK, new CategoryStat(12, 5));
        m.put(ScoreCategory.RESTAURANT, new CategoryStat(600, 360));
        m.put(ScoreCategory.CCTV, new CategoryStat(100, 75));
        return m;
    }

    @Test
    void 기준값에_모두_도달하면_100점() {
        assertThat(scorer.score(allAtCap(), DEFAULT)).isCloseTo(100.0, within(0.001));
    }

    @Test
    void 시설이_하나도_없으면_0점() {
        assertThat(scorer.score(Map.of(), DEFAULT)).isCloseTo(0.0, within(0.001));
    }

    @Test
    void 개수와_밀도가_각각_절반이면_카테고리_50점() {
        assertThat(ScoreCategory.PARK.score(6, 2.5)).isCloseTo(50.0, within(0.001));
    }

    @Test
    void 개수만_기준_도달하면_50점_밀도만_도달해도_50점() {
        assertThat(ScoreCategory.PARK.score(12, 0)).isCloseTo(50.0, within(0.001));
        assertThat(ScoreCategory.PARK.score(0, 5)).isCloseTo(50.0, within(0.001));
    }

    @Test
    void 기준값을_넘어도_100점을_넘지_않는다() {
        assertThat(ScoreCategory.CCTV.score(1000, 1000)).isCloseTo(100.0, within(0.001));
    }

    @Test
    void 가중치가_높은_항목이_최종_점수에_더_크게_반영된다() {
        // 편의점만 만점, 나머지 0점. 가중치 편의점 3, 나머지 1 → 3*100 / (3+5) = 37.5
        Map<ScoreCategory, CategoryStat> stats = Map.of(ScoreCategory.CONVENIENCE, new CategoryStat(35, 22));
        Weights weights = new Weights(3, 1, 1, 1, 1, 1);
        assertThat(scorer.score(stats, weights)).isCloseTo(37.5, within(0.001));
    }

    @Test
    void 안전수준_가중치는_CCTV에_적용된다() {
        Map<ScoreCategory, CategoryStat> stats = Map.of(ScoreCategory.CCTV, new CategoryStat(100, 75));
        Weights weights = new Weights(1, 1, 1, 1, 1, 3);
        assertThat(scorer.score(stats, weights)).isCloseTo(37.5, within(0.001));
    }

    @Test
    void 경찰은_안전_점수에_가산점으로_반영된다() {
        // CCTV 50점 + 경찰 2곳 가산점 10 = 안전 60점. 안전 가중치 3, 나머지 1 → 3*60 / (3+5) = 22.5
        Map<ScoreCategory, CategoryStat> stats = Map.of(
                ScoreCategory.CCTV, new CategoryStat(50, 37.5),
                ScoreCategory.POLICE, new CategoryStat(2, 0));
        Weights weights = new Weights(1, 1, 1, 1, 1, 3);
        assertThat(scorer.score(stats, weights)).isCloseTo(22.5, within(0.001));
    }

    @Test
    void 경찰은_가중_평균의_항목이_아니라서_가중치_합에_들어가지_않는다() {
        // 편의점 100점, 안전은 CCTV 0 + 경찰 가산점 10 = 10점. 가중치 편의점 3, 나머지 1
        // (3*100 + 1*10) / (3+5) = 38.75  (경찰 때문에 분모가 늘면 이 값이 달라진다)
        Map<ScoreCategory, CategoryStat> stats = Map.of(
                ScoreCategory.CONVENIENCE, new CategoryStat(35, 22),
                ScoreCategory.POLICE, new CategoryStat(5, 5));
        Weights weights = new Weights(3, 1, 1, 1, 1, 1);
        assertThat(scorer.score(stats, weights)).isCloseTo(38.75, within(0.001));
    }

    @Test
    void 모르는_코드는_null() {
        assertThat(ScoreCategory.fromCode("UNKNOWN")).isNull();
        assertThat(ScoreCategory.fromCode("CCTV")).isEqualTo(ScoreCategory.CCTV);
    }

    @Test
    void 경찰은_코드로_찾을_수_있다() {
        assertThat(ScoreCategory.fromCode("POLICE")).isEqualTo(ScoreCategory.POLICE);
    }
}