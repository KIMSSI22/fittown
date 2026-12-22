// 저장된 위치 두 곳을 각각 분석하고, 점수 통계만 AI 에 보내 비교 설명을 받는다

package com.fittown.backend.location.service;

import com.fittown.backend.ai.AiService;
import com.fittown.backend.ai.dto.LocationCategoryResult;
import com.fittown.backend.ai.dto.LocationCompareInput;
import com.fittown.backend.ai.dto.LocationCompareInput.Better;
import com.fittown.backend.ai.dto.LocationCompareInput.Side;
import com.fittown.backend.ai.dto.LocationCompareReport;
import com.fittown.backend.ai.dto.Weights;
import com.fittown.backend.common.exception.BusinessException;
import com.fittown.backend.common.exception.ErrorCode;
import com.fittown.backend.location.dto.LocationAnalyzeRequest;
import com.fittown.backend.location.dto.LocationAnalyzeResponse;
import com.fittown.backend.location.dto.LocationCompareRequest;
import com.fittown.backend.location.dto.LocationCompareResponse;
import com.fittown.backend.location.dto.LocationCompareResponse.Item;
import com.fittown.backend.location.dto.SavedLocationResponse;
import com.fittown.backend.location.repository.SavedLocationRepository;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class LocationCompareService {

    private final SavedLocationRepository savedLocationRepository;
    private final LocationAnalysisService locationAnalysisService;
    private final AiService aiService;

    public LocationCompareService(SavedLocationRepository savedLocationRepository,
                                  LocationAnalysisService locationAnalysisService,
                                  AiService aiService) {
        this.savedLocationRepository = savedLocationRepository;
        this.locationAnalysisService = locationAnalysisService;
        this.aiService = aiService;
    }

    public LocationCompareResponse compare(long userId, LocationCompareRequest request) {
        if (request.idA().equals(request.idB())) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "서로 다른 위치 두 곳을 골라 주세요");
        }
        Weights weights = request.weights() == null ? LocationScore.DEFAULT_WEIGHTS : request.weights();

        // 내 위치만 (최대 10개라 목록에서 찾는다). 남의 위치 id 를 보내도 찾지 못한다
        List<SavedLocationResponse> mine = savedLocationRepository.findAllByUserId(userId);
        SavedLocationResponse a = findMine(mine, request.idA());
        SavedLocationResponse b = findMine(mine, request.idB());

        LocationAnalyzeResponse analysisA = analyze(a, weights);
        LocationAnalyzeResponse analysisB = analyze(b, weights);
        Better better = better(analysisA.totalScore(), analysisB.totalScore());

        LocationCompareReport report = aiService.generateLocationCompareReport(
                new LocationCompareInput(weights, side(analysisA), side(analysisB), better));

        return new LocationCompareResponse(
                new Item(a.id(), a.alias(), analysisA),
                new Item(b.id(), b.alias(), analysisB),
                better, report);
    }

    private static SavedLocationResponse findMine(List<SavedLocationResponse> mine, long id) {
        return mine.stream()
                .filter(s -> s.id() == id)
                .findFirst()
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "저장된 위치를 찾을 수 없습니다"));
    }

    private LocationAnalyzeResponse analyze(SavedLocationResponse saved, Weights weights) {
        return locationAnalysisService.analyze(new LocationAnalyzeRequest(saved.lat(), saved.lng(), weights));
    }

    static Better better(int scoreA, int scoreB) {
        if (scoreA > scoreB) {
            return Better.A;
        }
        return scoreA < scoreB ? Better.B : Better.TIE;
    }

    /** AI 에 보낼 통계만 골라 담는다 (좌표, 시설 이름, 동 이름은 빼고) */
    private static Side side(LocationAnalyzeResponse analysis) {
        List<LocationCategoryResult> categories = analysis.categories().stream()
                .map(c -> new LocationCategoryResult(c.categoryName(), c.countWithin500m(), c.distanceM(), c.score()))
                .toList();
        String grade = switch (analysis.safety().grade()) {
            case HIGH -> "상";
            case MID -> "중";
            case LOW -> "하";
        };
        return new Side(categories, analysis.safety().cctvCountWithin500m(),
                analysis.safety().policeCountWithin500m(), grade, analysis.totalScore());
    }
}