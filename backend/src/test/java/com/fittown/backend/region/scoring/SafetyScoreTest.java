package com.fittown.backend.region.scoring;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.within;

import java.util.Map;
import org.junit.jupiter.api.Test;

class SafetyScoreTest {

    // CCTV 50대, 밀도 37.5 -> 개수 25 + 밀도 25 = 50점
    private static Map<ScoreCategory, CategoryStat> stats(int policeCount) {
        return Map.of(
                ScoreCategory.CCTV, new CategoryStat(50, 37.5),
                ScoreCategory.POLICE, new CategoryStat(policeCount, 0));
    }

    @Test
    void 경찰이_없으면_CCTV_점수_그대로() {
        assertThat(SafetyScore.score(stats(0))).isCloseTo(50, within(0.001));
    }

    @Test
    void 경찰_1곳은_5점_가산() {
        assertThat(SafetyScore.score(stats(1))).isCloseTo(55, within(0.001));
    }

    @Test
    void 경찰_2곳_이상은_10점_가산이고_더_늘어도_같다() {
        assertThat(SafetyScore.score(stats(2))).isCloseTo(60, within(0.001));
        assertThat(SafetyScore.score(stats(5))).isCloseTo(60, within(0.001));
    }

    @Test
    void 가산해도_100점을_넘지_않는다() {
        Map<ScoreCategory, CategoryStat> full = Map.of(
                ScoreCategory.CCTV, new CategoryStat(100, 75),
                ScoreCategory.POLICE, new CategoryStat(2, 0));
        assertThat(SafetyScore.score(full)).isCloseTo(100, within(0.001));
    }

    @Test
    void 통계에_없으면_0개로_본다() {
        assertThat(SafetyScore.score(Map.of())).isCloseTo(0, within(0.001));
        Map<ScoreCategory, CategoryStat> onlyPolice = Map.of(ScoreCategory.POLICE, new CategoryStat(2, 0));
        assertThat(SafetyScore.score(onlyPolice)).isCloseTo(10, within(0.001));
    }

    @Test
    void 경찰은_점수_항목이_아니다() {
        assertThat(ScoreCategory.POLICE.isScored()).isFalse();
        assertThat(ScoreCategory.CCTV.isScored()).isTrue();
    }
}