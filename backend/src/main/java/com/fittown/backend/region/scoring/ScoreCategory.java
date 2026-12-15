package com.fittown.backend.region.scoring;

/**
 * 카테고리별 점수 기준표.
 * 개수·밀도가 기준값에 도달하면 해당 부분 만점, 넘어도 더 오르지 않는다.
 * 기준값은 대전 상위 10% 값을 반올림한 초안이며, 전국 데이터를 적재하면 이 파일에서만 조정한다.
 */
public enum ScoreCategory {
    CONVENIENCE(35, 22),
    BUS_STOP(70, 20),
    HOSPITAL(55, 35),
    PARK(12, 5),
    RESTAURANT(600, 360),
    CCTV(100, 75);   // 안전수준 = CCTV 기준

    private static final double COUNT_PART = 50;
    private static final double DENSITY_PART = 50;

    private final double countCap;
    private final double densityCap;

    ScoreCategory(double countCap, double densityCap) {
        this.countCap = countCap;
        this.densityCap = densityCap;
    }

    /** 카테고리 점수 0~100 = 개수 50 + 밀도 50 */
    public double score(int count, double density) {
        double c = Math.min(Math.max(count, 0) / countCap, 1.0);
        double d = Math.min(Math.max(density, 0) / densityCap, 1.0);
        return COUNT_PART * c + DENSITY_PART * d;
    }

    /** DB의 category_code 문자열 → enum. 점수에 쓰지 않는 코드(POLICE 등)는 null */
    public static ScoreCategory fromCode(String code) {
        for (ScoreCategory category : values()) {
            if (category.name().equals(code)) {
                return category;
            }
        }
        return null;
    }
}