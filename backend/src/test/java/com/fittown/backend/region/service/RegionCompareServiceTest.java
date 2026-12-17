package com.fittown.backend.region.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fittown.backend.ai.dto.RegionCompareReport;
import com.fittown.backend.ai.dto.Weights;
import com.fittown.backend.common.exception.BusinessException;
import com.fittown.backend.region.dto.RegionCompareRequest;
import com.fittown.backend.region.dto.RegionCompareResponse;
import com.fittown.backend.region.dto.RegionCompareResponse.Better;
import com.fittown.backend.region.repository.RegionCompareRepository;
import com.fittown.backend.region.repository.RegionCompareRepository.RegionName;
import com.fittown.backend.region.repository.SavedRegionRepository;
import com.fittown.backend.region.scoring.CategoryStat;
import com.fittown.backend.region.scoring.RegionScorer;
import com.fittown.backend.region.scoring.ScoreCategory;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class RegionCompareServiceTest {

    private static final String A = "3017051000";
    private static final String B = "3017052000";

    private SavedRegionRepository savedRepository;
    private RegionCompareRepository compareRepository;
    private RegionCompareReportService reportService;
    private RegionCompareService service;

    @BeforeEach
    void setUp() {
        savedRepository = mock(SavedRegionRepository.class);
        compareRepository = mock(RegionCompareRepository.class);
        reportService = mock(RegionCompareReportService.class);
        service = new RegionCompareService(savedRepository, compareRepository,
                new RegionCompareCalculator(new RegionScorer()), reportService);
    }

    @Test
    void 같은_지역이면_오류() {
        assertThrows(BusinessException.class,
                () -> service.compare(1L, new RegionCompareRequest(A, A, null)));
    }

    @Test
    void 코드_형식이_틀리면_오류() {
        assertThrows(BusinessException.class,
                () -> service.compare(1L, new RegionCompareRequest("abc", B, null)));
    }

    @Test
    void 중요도가_범위를_벗어나면_오류() {
        assertThrows(BusinessException.class,
                () -> service.compare(1L, new RegionCompareRequest(A, B, new Weights(4, 2, 2, 2, 2, 2))));
    }

    @Test
    void 저장하지_않은_지역이면_오류이고_통계는_조회하지_않는다() {
        when(savedRepository.exists(1L, A)).thenReturn(true);
        when(savedRepository.exists(1L, B)).thenReturn(false);

        assertThrows(BusinessException.class,
                () -> service.compare(1L, new RegionCompareRequest(A, B, null)));
        verify(compareRepository, never()).findStats(anyString());
        verify(reportService, never()).get(any(), any(), any());
    }

    @Test
    void 비교_결과에_이름_점수_더나은쪽_리포트가_담긴다() {
        when(savedRepository.exists(1L, A)).thenReturn(true);
        when(savedRepository.exists(1L, B)).thenReturn(true);
        when(compareRepository.findName(A)).thenReturn(Optional.of(new RegionName("대전", "서구", "탄방동")));
        when(compareRepository.findName(B)).thenReturn(Optional.of(new RegionName("대전", "대덕구", "대화동")));
        when(compareRepository.findStats(A))
                .thenReturn(Map.of(ScoreCategory.CONVENIENCE, new CategoryStat(35, 22)));
        when(compareRepository.findStats(B)).thenReturn(Map.of());
        when(reportService.get(any(), any(), any()))
                .thenReturn(new RegionCompareReport("가", "나", "다"));

        RegionCompareResponse result = service.compare(1L, new RegionCompareRequest(A, B, null));

        assertEquals(Better.A, result.better());
        assertEquals("탄방동", result.a().dongName());
        assertEquals("대화동", result.b().dongName());
        assertEquals(17, result.a().totalScore());
        assertEquals(0, result.b().totalScore());
        assertEquals("다", result.report().conclusion());
    }

    @Test
    void 중요도를_보내면_총점에_반영되어_더_나은_쪽이_바뀐다() {
        when(savedRepository.exists(1L, A)).thenReturn(true);
        when(savedRepository.exists(1L, B)).thenReturn(true);
        when(compareRepository.findName(A)).thenReturn(Optional.of(new RegionName("대전", "서구", "탄방동")));
        when(compareRepository.findName(B)).thenReturn(Optional.of(new RegionName("대전", "대덕구", "대화동")));
        // A는 편의점만 만점, B는 공원만 만점
        when(compareRepository.findStats(A))
                .thenReturn(Map.of(ScoreCategory.CONVENIENCE, new CategoryStat(35, 22)));
        when(compareRepository.findStats(B))
                .thenReturn(Map.of(ScoreCategory.PARK, new CategoryStat(12, 5)));
        when(reportService.get(any(), any(), any()))
                .thenReturn(new RegionCompareReport("가", "나", "다"));

        // 기본 중요도면 동점
        assertEquals(Better.TIE, service.compare(1L, new RegionCompareRequest(A, B, null)).better());
        // 공원을 중요하게 보면 B가 높다
        assertEquals(Better.B,
                service.compare(1L, new RegionCompareRequest(A, B, new Weights(1, 1, 1, 3, 1, 1))).better());
    }
}