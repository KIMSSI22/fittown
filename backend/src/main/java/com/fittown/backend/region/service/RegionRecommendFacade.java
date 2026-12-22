package com.fittown.backend.region.service;

import com.fittown.backend.ai.dto.Weights;
import com.fittown.backend.common.exception.BusinessException;
import com.fittown.backend.common.exception.ErrorCode;
import com.fittown.backend.region.dto.CenterPoint;
import com.fittown.backend.region.dto.FacilityCounts;
import com.fittown.backend.region.dto.RecommendRequest;
import com.fittown.backend.region.dto.RecommendResponse;
import com.fittown.backend.region.dto.RecommendedRegion;
import com.fittown.backend.region.dto.RegionGeometry;
import com.fittown.backend.region.dto.ScoredRegion;
import com.fittown.backend.region.repository.RegionGeometryRepository;
import com.fittown.backend.region.scoring.CategoryStat;
import com.fittown.backend.region.scoring.ScoreCategory;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;

/** 요청 검증 → 점수 계산 → 응답 조립 */
@Service
public class RegionRecommendFacade {

    private static final Weights DEFAULT_WEIGHTS = new Weights(2, 2, 2, 2, 2, 2);

    private final RegionRecommendService recommendService;
    private final RegionGeometryRepository geometryRepository;

    public RegionRecommendFacade(RegionRecommendService recommendService, RegionGeometryRepository geometryRepository) {
        this.recommendService = recommendService;
        this.geometryRepository = geometryRepository;
    }

    public RecommendResponse recommend(RecommendRequest request) {
        if (request == null) {
            throw invalid("요청 본문이 필요합니다");
        }
        String sidoCode = request.sidoCode();
        String sigunguCode = request.sigunguCode();
        if (sigunguCode != null && sigunguCode.isBlank()) {
            sigunguCode = null;
        }
        Weights weights = request.weights() == null ? DEFAULT_WEIGHTS : request.weights();

        validateCodes(sidoCode, sigunguCode);
        validateWeights(weights);

        List<ScoredRegion> top = recommendService.recommend(sidoCode, sigunguCode, weights);
        if (top.isEmpty()) {
            return new RecommendResponse(List.of());
        }

        Map<String, RegionGeometry> geometries = geometryRepository
                .findByAdmCodes(top.stream().map(ScoredRegion::admCode).toList())
                .stream()
                .collect(Collectors.toMap(RegionGeometry::admCode, Function.identity()));

        List<RecommendedRegion> regions = new ArrayList<>();
        for (int i = 0; i < top.size(); i++) {
            ScoredRegion scored = top.get(i);
            RegionGeometry geometry = geometries.get(scored.admCode());
            regions.add(new RecommendedRegion(
                    i + 1,
                    scored.admCode(),
                    geometry.sidoName(),
                    scored.sigunguName(),
                    scored.dongName(),
                    (int) Math.round(scored.score()),
                    toCounts(scored.stats()),
                    new CenterPoint(geometry.lat(), geometry.lng()),
                    geometry.boundary()));
        }
        return new RecommendResponse(regions);
    }

    private void validateCodes(String sidoCode, String sigunguCode) {
        if (sidoCode == null || !sidoCode.matches("\\d{2}")) {
            throw invalid("시도 코드는 숫자 2자리여야 합니다");
        }
        if (sigunguCode != null) {
            if (!sigunguCode.matches("\\d{5}") || !sigunguCode.startsWith(sidoCode)) {
                throw invalid("시군구 코드는 시도 코드로 시작하는 숫자 5자리여야 합니다");
            }
        }
    }

    private void validateWeights(Weights w) {
        int[] values = {w.convenience(), w.busStop(), w.hospital(), w.park(), w.restaurant(), w.safety()};
        for (int value : values) {
            if (value < 1 || value > 3) {
                throw invalid("가중치는 6개 항목 모두 1~3 사이여야 합니다");
            }
        }
    }

    private FacilityCounts toCounts(Map<ScoreCategory, CategoryStat> stats) {
        return new FacilityCounts(
                count(stats, ScoreCategory.CONVENIENCE),
                count(stats, ScoreCategory.BUS_STOP),
                count(stats, ScoreCategory.HOSPITAL),
                count(stats, ScoreCategory.PARK),
                count(stats, ScoreCategory.RESTAURANT),
                count(stats, ScoreCategory.CCTV),
                count(stats, ScoreCategory.POLICE));
    }

    private int count(Map<ScoreCategory, CategoryStat> stats, ScoreCategory category) {
        CategoryStat stat = stats.get(category);
        return stat == null ? 0 : stat.count();
    }

    private BusinessException invalid(String message) {
        return new BusinessException(ErrorCode.INVALID_INPUT, message);
    }
}