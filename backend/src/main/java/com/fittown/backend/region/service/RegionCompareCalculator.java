package com.fittown.backend.region.service;

import com.fittown.backend.ai.dto.Weights;
import com.fittown.backend.region.dto.RegionCompareResponse.Better;
import com.fittown.backend.region.dto.RegionCompareResponse.CategoryResult;
import com.fittown.backend.region.dto.RegionCompareResponse.Grade;
import com.fittown.backend.region.dto.RegionCompareResponse.Item;
import com.fittown.backend.region.dto.RegionCompareResponse.Safety;
import com.fittown.backend.region.scoring.CategoryStat;
import com.fittown.backend.region.scoring.RegionScorer;
import com.fittown.backend.region.scoring.ScoreCategory;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Component;

/** 지역 비교의 계산 부분. DB나 AI 없이 점수, 안전등급, 더 나은 쪽만 정한다 */
@Component
public class RegionCompareCalculator {

    static final int GRADE_HIGH_MIN = 60;
    static final int GRADE_MID_MIN = 30;

    /** 총점은 중요도를 모두 같게 둔다 (비교 캐시가 중요도를 쓰지 않기 때문) */
    private static final Weights EQUAL = new Weights(2, 2, 2, 2, 2, 2);

    private final RegionScorer scorer;

    public RegionCompareCalculator(RegionScorer scorer) {
        this.scorer = scorer;
    }

    /** stats에 없는 카테고리는 시설 0개로 본다 */
    public Item toItem(String admCode, String sidoName, String sigunguName, String dongName,
                       Map<ScoreCategory, CategoryStat> stats) {
        List<CategoryResult> categories = new ArrayList<>();
        for (ScoreCategory category : ScoreCategory.values()) {
            if (category == ScoreCategory.CCTV) {
                continue;
            }
            CategoryStat stat = statOf(stats, category);
            categories.add(new CategoryResult(
                    category.name(), nameOf(category), stat.count(),
                    round1(stat.density()), roundScore(category, stat)));
        }

        CategoryStat cctv = statOf(stats, ScoreCategory.CCTV);
        int cctvScore = roundScore(ScoreCategory.CCTV, cctv);
        Safety safety = new Safety(gradeOf(cctvScore), cctvScore, cctv.count(), round1(cctv.density()));

        int total = (int) Math.round(scorer.score(stats, EQUAL));
        return new Item(admCode, sidoName, sigunguName, dongName, total, categories, safety);
    }

    public static Grade gradeOf(int cctvScore) {
        if (cctvScore >= GRADE_HIGH_MIN) {
            return Grade.HIGH;
        }
        return cctvScore >= GRADE_MID_MIN ? Grade.MID : Grade.LOW;
    }

    /** 화면에 보이는 정수 점수끼리 비교한다. 같으면 TIE */
    public static Better better(int scoreA, int scoreB) {
        if (scoreA > scoreB) {
            return Better.A;
        }
        return scoreA < scoreB ? Better.B : Better.TIE;
    }

    private static CategoryStat statOf(Map<ScoreCategory, CategoryStat> stats, ScoreCategory category) {
        return stats.getOrDefault(category, new CategoryStat(0, 0));
    }

    private static int roundScore(ScoreCategory category, CategoryStat stat) {
        return (int) Math.round(category.score(stat.count(), stat.density()));
    }

    private static double round1(double value) {
        return Math.round(value * 10) / 10.0;
    }

    private static String nameOf(ScoreCategory category) {
        return switch (category) {
            case CONVENIENCE -> "편의점";
            case BUS_STOP -> "정류장";
            case HOSPITAL -> "병원";
            case PARK -> "공원";
            case RESTAURANT -> "음식점";
            case CCTV -> "안전";
        };
    }
}