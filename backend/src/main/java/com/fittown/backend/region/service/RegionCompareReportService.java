package com.fittown.backend.region.service;

import com.fittown.backend.ai.AiService;
import com.fittown.backend.ai.dto.RegionCompareInput;
import com.fittown.backend.ai.dto.RegionCompareReport;
import com.fittown.backend.ai.dto.Weights;
import com.fittown.backend.region.dto.RegionCompareResponse.CategoryResult;
import com.fittown.backend.region.dto.RegionCompareResponse.Item;
import com.fittown.backend.region.dto.RegionCompareResponse.Safety;
import com.fittown.backend.region.repository.CompareReportCacheRepository;
import java.util.List;
import java.util.Optional;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.ObjectMapper;

/**
 * AI 지역 비교 리포트. 캐시(현재 데이터 버전)를 먼저 보고, 없으면 AI를 호출해 저장한다.
 * 캐시는 두 지역을 코드순(a < b)으로 정렬해 저장하므로, 사용자가 고른 순서가 반대면 A/B 설명을 맞바꿔 돌려준다.
 * 캐시 저장이나 읽기에 실패해도 비교 자체는 막지 않는다.
 */
@Service
public class RegionCompareReportService {

    private static final Logger log = LoggerFactory.getLogger(RegionCompareReportService.class);

    private final CompareReportCacheRepository cacheRepository;
    private final AiService aiService;
    private final ObjectMapper objectMapper;

    public RegionCompareReportService(CompareReportCacheRepository cacheRepository,
                                      AiService aiService,
                                      ObjectMapper objectMapper) {
        this.cacheRepository = cacheRepository;
        this.aiService = aiService;
        this.objectMapper = objectMapper;
    }

    /** a, b 는 사용자가 고른 순서. 돌려주는 summaryA 는 a, summaryB 는 b 의 설명이다 */
    public RegionCompareReport get(Item a, Item b, Weights weights) {
        boolean swapped = a.admCode().compareTo(b.admCode()) > 0;
        Item first = swapped ? b : a;
        Item second = swapped ? a : b;

        // 캐시는 기본 중요도일 때만 쓴다. 중요도가 바뀌면 설명도 달라지므로 매번 AI를 부른다
        Optional<Integer> version = RegionCompareCalculator.isDefault(weights)
                ? cacheRepository.currentVersion()
                : Optional.empty();
        if (version.isPresent()) {
            RegionCompareReport cached = readCache(first.admCode(), second.admCode(), version.get());
            if (cached != null) {
                return orient(cached, swapped);
            }
        }

        RegionCompareReport report = aiService.generateRegionCompareReport(toInput(first, second, weights));
        version.ifPresent(v -> writeCache(first.admCode(), second.admCode(), v, report));
        return orient(report, swapped);
    }

    private RegionCompareReport readCache(String codeA, String codeB, int version) {
        try {
            Optional<String> json = cacheRepository.find(codeA, codeB, version);
            return json.isPresent() ? objectMapper.readValue(json.get(), RegionCompareReport.class) : null;
        } catch (RuntimeException e) { // JacksonException 포함. 못 읽으면 캐시가 없는 것으로 본다
            log.warn("지역 비교 캐시를 읽지 못해 새로 만듭니다: {}", e.getClass().getSimpleName());
            return null;
        }
    }

    private void writeCache(String codeA, String codeB, int version, RegionCompareReport report) {
        try {
            cacheRepository.insert(codeA, codeB, version, objectMapper.writeValueAsString(report));
        } catch (RuntimeException e) {
            log.warn("지역 비교 캐시를 저장하지 못했습니다: {}", e.getClass().getSimpleName());
        }
    }

    private static RegionCompareReport orient(RegionCompareReport report, boolean swapped) {
        return swapped
                ? new RegionCompareReport(report.summaryB(), report.summaryA(), report.conclusion())
                : report;
    }

    private static RegionCompareInput toInput(Item first, Item second, Weights weights) {
        return new RegionCompareInput(
                weights,
                fullName(first), side(first),
                fullName(second), side(second),
                RegionCompareInput.Better.valueOf(
                        RegionCompareCalculator.better(first.totalScore(), second.totalScore()).name()));
    }

    private static String fullName(Item item) {
        return item.sidoName() + " " + item.sigunguName() + " " + item.dongName();
    }

    private static RegionCompareInput.Side side(Item item) {
        List<RegionCompareInput.Category> categories = item.categories().stream()
                .map((CategoryResult c) -> new RegionCompareInput.Category(
                        c.categoryName(), c.count(), c.densityPerKm2(), c.score()))
                .toList();
        Safety s = item.safety();
        String grade = switch (s.grade()) {
            case HIGH -> "상";
            case MID -> "중";
            case LOW -> "하";
        };
        return new RegionCompareInput.Side(categories,
                new RegionCompareInput.Safety(grade, s.cctvCount(), s.densityPerKm2(), s.score(), s.policeCount()),
                item.totalScore());
    }
}