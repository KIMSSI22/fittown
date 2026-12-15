package com.fittown.backend.region.service;

import com.fittown.backend.ai.dto.Weights;
import com.fittown.backend.region.dto.RegionStatRow;
import com.fittown.backend.region.dto.ScoredRegion;
import com.fittown.backend.region.repository.RegionStatQueryRepository;
import com.fittown.backend.region.scoring.CategoryStat;
import com.fittown.backend.region.scoring.RegionScorer;
import com.fittown.backend.region.scoring.ScoreCategory;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

@Service
public class RegionRecommendService {

    public static final int TOP_N = 5;

    private final RegionStatQueryRepository statRepository;
    private final RegionScorer scorer;

    public RegionRecommendService(RegionStatQueryRepository statRepository, RegionScorer scorer) {
        this.statRepository = statRepository;
        this.scorer = scorer;
    }

    /** 점수 상위 TOP_N 개 동. 점수가 같으면 행정동코드 오름차순 */
    public List<ScoredRegion> recommend(String sidoCode, String sigunguCode, Weights weights) {
        List<RegionStatRow> rows = statRepository.findStats(sidoCode, sigunguCode);

        Map<String, List<RegionStatRow>> byRegion = rows.stream()
                .collect(Collectors.groupingBy(RegionStatRow::admCode, LinkedHashMap::new, Collectors.toList()));

        return byRegion.values().stream()
                .map(group -> toScored(group, weights))
                .sorted(Comparator.comparingDouble(ScoredRegion::score).reversed()
                        .thenComparing(ScoredRegion::admCode))
                .limit(TOP_N)
                .toList();
    }

    private ScoredRegion toScored(List<RegionStatRow> group, Weights weights) {
        RegionStatRow first = group.get(0);
        Map<ScoreCategory, CategoryStat> stats = new EnumMap<>(ScoreCategory.class);
        for (RegionStatRow row : group) {
            ScoreCategory category = ScoreCategory.fromCode(row.categoryCode());
            if (category != null) {
                stats.put(category, new CategoryStat(row.count(), row.density()));
            }
        }
        double score = scorer.score(stats, weights);
        return new ScoredRegion(first.admCode(), first.sigunguName(), first.dongName(), score, stats);
    }
}