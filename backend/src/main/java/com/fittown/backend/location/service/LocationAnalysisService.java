// 위치 하나를 받아 카테고리별 거리·점수, 안전수준, 총점을 계산

package com.fittown.backend.location.service;

import com.fittown.backend.ai.dto.Weights;
import com.fittown.backend.common.exception.BusinessException;
import com.fittown.backend.common.exception.ErrorCode;
import com.fittown.backend.location.dto.LocationAnalyzeRequest;
import com.fittown.backend.location.dto.LocationAnalyzeResponse;
import com.fittown.backend.location.dto.LocationAnalyzeResponse.CategoryAnalysis;
import com.fittown.backend.location.dto.LocationAnalyzeResponse.DistanceType;
import com.fittown.backend.location.dto.LocationAnalyzeResponse.NearestFacility;
import com.fittown.backend.location.dto.LocationAnalyzeResponse.SafetyGrade;
import com.fittown.backend.location.dto.LocationAnalyzeResponse.SafetyResult;
import com.fittown.backend.location.repository.LocationQueryRepository;
import com.fittown.backend.location.repository.LocationQueryRepository.CategoryRow;
import com.fittown.backend.location.repository.LocationQueryRepository.RegionRow;
import com.fittown.backend.route.dto.LatLng;
import com.fittown.backend.route.dto.WalkOption;
import com.fittown.backend.route.tmap.TmapClient;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

@Service
public class LocationAnalysisService {

    private static final Logger log = LoggerFactory.getLogger(LocationAnalysisService.class);

    /** 직선거리가 이 이하면 TMAP 을 부르지 않는다 (도보 거리와 차이가 거의 없음) */
    private static final int SKIP_TMAP_M = 50;

    /** 화면 표시 순서. CCTV 와 경찰은 거리 대신 안전수준으로 따로 계산 */
    private static final List<String> DISTANCE_CATEGORIES =
            List.of("CONVENIENCE", "BUS_STOP", "HOSPITAL", "PARK", "RESTAURANT");
    private static final String CCTV = "CCTV";
    private static final String POLICE = "POLICE";

    private final LocationQueryRepository repository;
    private final TmapClient tmapClient;

    public LocationAnalysisService(LocationQueryRepository repository, TmapClient tmapClient) {
        this.repository = repository;
        this.tmapClient = tmapClient;
    }

    public LocationAnalyzeResponse analyze(LocationAnalyzeRequest request) {
        Weights weights = request.weights() == null ? LocationScore.DEFAULT_WEIGHTS : request.weights();
        if (!LocationScore.isValid(weights)) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "중요도는 1~3 사이여야 합니다");
        }

        double lat = request.lat();
        double lng = request.lng();
        RegionRow region = repository.findRegion(lat, lng)
                .orElseThrow(() -> new BusinessException(ErrorCode.INVALID_INPUT, "대전 안의 위치만 분석할 수 있습니다"));

        Map<String, CategoryRow> rows = repository.findNearby(lat, lng).stream()
                .collect(Collectors.toMap(CategoryRow::code, Function.identity()));

        // TMAP 남은 호출 수가 이번 분석에 필요한 수보다 적으면 전부 직선거리로
        long needed = DISTANCE_CATEGORIES.stream()
                .map(rows::get)
                .filter(row -> row != null && needsTmap(row))
                .count();
        boolean useTmap = tmapClient.remainingCalls() >= needed;

        LatLng origin = new LatLng(lat, lng);
        List<CategoryAnalysis> categories = new ArrayList<>();
        for (String code : DISTANCE_CATEGORIES) {
            CategoryRow row = rows.get(code);
            if (row != null) {
                categories.add(analyzeCategory(origin, row, useTmap));
            }
        }

        CategoryRow cctv = rows.get(CCTV);
        CategoryRow police = rows.get(POLICE);
        int cctvCount = cctv == null ? 0 : cctv.countWithin500m();
        int policeCount = police == null ? 0 : police.countWithin500m();
        SafetyGrade grade = LocationScore.safetyGrade(LocationScore.effectiveCctv(cctvCount, policeCount));
        SafetyResult safety = new SafetyResult(cctvCount, policeCount, grade, LocationScore.safetyScore(grade));

        int total = LocationScore.totalScore(weights,
                scoreOf(categories, "CONVENIENCE"), scoreOf(categories, "BUS_STOP"),
                scoreOf(categories, "HOSPITAL"), scoreOf(categories, "PARK"),
                scoreOf(categories, "RESTAURANT"), safety.score());

        return new LocationAnalyzeResponse(lat, lng, region.admCode(), region.dongName(),
                categories, safety, total);
    }

    private CategoryAnalysis analyzeCategory(LatLng origin, CategoryRow row, boolean useTmap) {
        if (row.nearestId() == null) {   // 대전에 이 시설이 하나도 없음
            return result(row, null, null, null, true);
        }
        NearestFacility nearest = new NearestFacility(
                row.nearestId(), row.nearestName(), row.nearestLat(), row.nearestLng());
        int straight = row.straightDistanceM();

        if (straight > LocationScore.MAX_DISTANCE_M) {   // 도보는 직선보다 길어서 2km 초과가 확실
            return result(row, nearest, null, null, true);
        }
        if (!useTmap || !needsTmap(row)) {
            return result(row, nearest, straight, DistanceType.STRAIGHT, false);
        }
        try {
            int walk = tmapClient.walkRoute(origin,
                    new LatLng(nearest.lat(), nearest.lng()), WalkOption.SHORTEST).distanceM();
            if (walk > LocationScore.MAX_DISTANCE_M) {
                return result(row, nearest, null, null, true);
            }
            return result(row, nearest, walk, DistanceType.WALK, false);
        } catch (BusinessException e) {   // TMAP 실패나 한도 초과: 이 항목만 직선거리
            log.warn("도보 거리 대신 직선거리 사용 ({}): {}", row.code(), e.getMessage());
            return result(row, nearest, straight, DistanceType.STRAIGHT, false);
        }
    }

    /** 50m 초과 2km 이하일 때만 TMAP 으로 도보 거리를 구한다 */
    private static boolean needsTmap(CategoryRow row) {
        Integer d = row.straightDistanceM();
        return d != null && d > SKIP_TMAP_M && d <= LocationScore.MAX_DISTANCE_M;
    }

    private static CategoryAnalysis result(CategoryRow row, NearestFacility nearest,
                                           Integer distanceM, DistanceType type, boolean overTwoKm) {
        return new CategoryAnalysis(row.code(), row.name(), row.countWithin500m(), nearest,
                distanceM, type, overTwoKm, LocationScore.distanceScore(distanceM));
    }

    private static int scoreOf(List<CategoryAnalysis> categories, String code) {
        return categories.stream()
                .filter(c -> c.categoryCode().equals(code))
                .mapToInt(CategoryAnalysis::score)
                .findFirst()
                .orElse(0);
    }
}