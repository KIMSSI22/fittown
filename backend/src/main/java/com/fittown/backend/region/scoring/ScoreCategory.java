package com.fittown.backend.region.scoring;

/**
 * 카테고리별 점수 기준표.
 * 개수·밀도가 기준값에 도달하면 해당 부분 만점, 넘어도 더 오르지 않는다.
 * 기준값은 대전 상위 10% 값을 반올림한 초안이며, 전국 데이터를 적재하면 이 파일에서만 조정한다.
 *
 * POLICE 는 점수 항목이 아니다. 안전 점수에 더하는 가산점의 재료라서 개수만 쓰고,
 * 가중 평균이나 항목별 점수 계산에서는 빠진다. (SafetyScore 참고)
 */
public enum ScoreCategory {
    CONVENIENCE(35, 22),
    BUS_STOP(70, 20),
    HOSPITAL(55, 35),
    PARK(12, 5),
    RESTAURANT(600, 360),
    CCTV(100, 75),   // 안전수준 = CCTV 점수 + 경찰 가산점
    POLICE;          // 점수 항목이 아님

    private static final double COUNT_PART = 50;
    private static final double DENSITY_PART = 50;

    private final double countCap;
    private final double densityCap;
    private final boolean scored;

    ScoreCategory(double countCap, double densityCap) {
        this(countCap, densityCap, true);
    }

    ScoreCategory() {
        this(0, 0, false);
    }

    ScoreCategory(double countCap, double densityCap, boolean scored) {
        this.countCap = countCap;
        this.densityCap = densityCap;
        this.scored = scored;
    }

    /** 개수·밀도로 점수를 매기는 카테고리인지. 경찰은 false */
    public boolean isScored() {
        return scored;
    }

    /** 카테고리 점수 0~100 = 개수 50 + 밀도 50 */
    public double score(int count, double density) {
        if (!scored) {
            throw new IllegalStateException(name() + " 은(는) 점수 항목이 아닙니다");
        }
        double c = Math.min(Math.max(count, 0) / countCap, 1.0);
        double d = Math.min(Math.max(density, 0) / densityCap, 1.0);
        return COUNT_PART * c + DENSITY_PART * d;
    }

    /** DB의 category_code 문자열 → enum. 모르는 코드는 null */
    public static ScoreCategory fromCode(String code) {
        for (ScoreCategory category : values()) {
            if (category.name().equals(code)) {
                return category;
            }
        }
        return null;
    }
}