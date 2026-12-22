package com.fittown.backend.region.scoring;

import java.util.Map;

/**
 * 동 단위 안전 점수 = CCTV 점수(0~100) + 경찰 가산점, 상한 100.
 * 경찰이 없는 동의 점수는 CCTV 점수 그대로라서 등급 기준(상 60, 중 30)이 달라지지 않는다.
 * 면적이 넓은 외곽 동이 불리해지지 않도록 경찰은 밀도 없이 개수만 본다.
 */
public final class SafetyScore {

    static final int BONUS_ONE = 5;            // 경찰 1곳
    static final int BONUS_TWO_OR_MORE = 10;   // 경찰 2곳 이상
    static final double MAX = 100;

    private SafetyScore() {
    }

    /** stats 에 CCTV, POLICE 가 없으면 0개로 본다 */
    public static double score(Map<ScoreCategory, CategoryStat> stats) {
        CategoryStat cctv = stats.getOrDefault(ScoreCategory.CCTV, new CategoryStat(0, 0));
        CategoryStat police = stats.getOrDefault(ScoreCategory.POLICE, new CategoryStat(0, 0));
        double cctvScore = ScoreCategory.CCTV.score(cctv.count(), cctv.density());
        return Math.min(MAX, cctvScore + policeBonus(police.count()));
    }

    public static int policeBonus(int policeCount) {
        if (policeCount >= 2) {
            return BONUS_TWO_OR_MORE;
        }
        return policeCount == 1 ? BONUS_ONE : 0;
    }
}