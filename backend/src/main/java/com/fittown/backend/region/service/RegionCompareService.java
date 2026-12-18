package com.fittown.backend.region.service;

import com.fittown.backend.common.exception.BusinessException;
import com.fittown.backend.common.exception.ErrorCode;
import com.fittown.backend.region.dto.RegionCompareRequest;
import com.fittown.backend.region.dto.RegionCompareResponse;
import com.fittown.backend.region.dto.RegionCompareResponse.Item;
import com.fittown.backend.region.repository.RegionCompareRepository;
import com.fittown.backend.region.repository.RegionCompareRepository.RegionName;
import com.fittown.backend.region.repository.SavedRegionRepository;
import com.fittown.backend.ai.dto.Weights;
import org.springframework.stereotype.Service;

/** 내가 저장한 지역 두 곳을 비교한다. (AI 설명은 C-3에서 붙인다) */
@Service
public class RegionCompareService {

    private final SavedRegionRepository savedRegionRepository;
    private final RegionCompareRepository compareRepository;
    private final RegionCompareCalculator calculator;
    private final RegionCompareReportService reportService;

    public RegionCompareService(SavedRegionRepository savedRegionRepository,
                                RegionCompareRepository compareRepository,
                                RegionCompareCalculator calculator,
                                RegionCompareReportService reportService) {
        this.savedRegionRepository = savedRegionRepository;
        this.compareRepository = compareRepository;
        this.calculator = calculator;
        this.reportService = reportService;
    }

    public RegionCompareResponse compare(long userId, RegionCompareRequest request) {
        String codeA = request.admCodeA();
        String codeB = request.admCodeB();
        validate(codeA);
        validate(codeB);
        if (codeA.equals(codeB)) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "서로 다른 지역 두 곳을 골라 주세요");
        }
        Weights weights = resolveWeights(request.weights());
        // 내 저장 목록에 있는 지역만. 남의 지역이나 저장하지 않은 지역은 찾을 수 없는 것으로 본다
        requireSaved(userId, codeA);
        requireSaved(userId, codeB);

        Item a = item(codeA, weights);
        Item b = item(codeB, weights);
        return new RegionCompareResponse(
                RegionCompareCalculator.better(a.totalScore(), b.totalScore()), a, b,
                reportService.get(a, b, weights));
    }

    private Item item(String admCode, Weights weights) {
        RegionName name = compareRepository.findName(admCode)
                .orElseThrow(() -> new BusinessException(ErrorCode.NOT_FOUND, "존재하지 않는 지역이에요"));
        return calculator.toItem(admCode, name.sidoName(), name.sigunguName(), name.dongName(),
                compareRepository.findStats(admCode), weights);
    }

    /** 보내지 않으면 기본값, 보냈다면 각 항목이 1~3이어야 한다 */
    private static Weights resolveWeights(Weights weights) {
        if (weights == null) {
            return RegionCompareCalculator.DEFAULT_WEIGHTS;
        }
        int[] values = {weights.convenience(), weights.busStop(), weights.hospital(),
                weights.park(), weights.restaurant(), weights.safety()};
        for (int v : values) {
            if (v < 1 || v > 3) {
                throw new BusinessException(ErrorCode.INVALID_INPUT, "중요도는 1~3이어야 합니다");
            }
        }
        return weights;
    }

    private void requireSaved(long userId, String admCode) {
        if (!savedRegionRepository.exists(userId, admCode)) {
            throw new BusinessException(ErrorCode.NOT_FOUND, "저장된 지역을 찾을 수 없어요");
        }
    }

    private void validate(String admCode) {
        if (admCode == null || !admCode.matches("\\d{10}")) {
            throw new BusinessException(ErrorCode.INVALID_INPUT, "행정동 코드는 숫자 10자리여야 합니다");
        }
    }
}