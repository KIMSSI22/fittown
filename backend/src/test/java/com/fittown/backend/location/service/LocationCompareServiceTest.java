package com.fittown.backend.location.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.fittown.backend.ai.AiService;
import com.fittown.backend.ai.dto.LocationCompareInput;
import com.fittown.backend.ai.dto.LocationCompareInput.Better;
import com.fittown.backend.ai.dto.LocationCompareReport;
import com.fittown.backend.common.exception.BusinessException;
import com.fittown.backend.common.exception.ErrorCode;
import com.fittown.backend.location.dto.LocationAnalyzeRequest;
import com.fittown.backend.location.dto.LocationAnalyzeResponse;
import com.fittown.backend.location.dto.LocationAnalyzeResponse.CategoryAnalysis;
import com.fittown.backend.location.dto.LocationAnalyzeResponse.DistanceType;
import com.fittown.backend.location.dto.LocationAnalyzeResponse.NearestFacility;
import com.fittown.backend.location.dto.LocationAnalyzeResponse.SafetyGrade;
import com.fittown.backend.location.dto.LocationAnalyzeResponse.SafetyResult;
import com.fittown.backend.location.dto.LocationCompareRequest;
import com.fittown.backend.location.dto.LocationCompareResponse;
import com.fittown.backend.location.dto.SavedLocationResponse;
import com.fittown.backend.location.repository.SavedLocationRepository;
import java.time.OffsetDateTime;
import java.util.List;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class LocationCompareServiceTest {

    private static final long USER = 1L;

    private SavedLocationRepository saved;
    private LocationAnalysisService analysis;
    private AiService ai;
    private LocationCompareService service;

    @BeforeEach
    void setUp() {
        saved = mock(SavedLocationRepository.class);
        analysis = mock(LocationAnalysisService.class);
        ai = mock(AiService.class);
        service = new LocationCompareService(saved, analysis, ai);
        when(saved.findAllByUserId(USER)).thenReturn(List.of(
                new SavedLocationResponse(1L, "회사 근처", 36.3328, 127.4342, "중앙동", OffsetDateTime.now()),
                new SavedLocationResponse(2L, "자취방 후보", 36.3504, 127.3845, "둔산동", OffsetDateTime.now())));
    }

    @Test
    void 총점이_높은_쪽을_고르고_AI에는_이름과_좌표를_보내지_않는다() {
        when(analysis.analyze(new LocationAnalyzeRequest(36.3328, 127.4342, LocationScore.DEFAULT_WEIGHTS))).thenReturn(result(80));
        when(analysis.analyze(new LocationAnalyzeRequest(36.3504, 127.3845, LocationScore.DEFAULT_WEIGHTS))).thenReturn(result(65));
        when(ai.generateLocationCompareReport(any())).thenReturn(new LocationCompareReport("가", "나", "다"));

        LocationCompareResponse response = service.compare(USER, new LocationCompareRequest(1L, 2L, null));

        assertThat(response.better()).isEqualTo(Better.A);
        assertThat(response.a().alias()).isEqualTo("회사 근처");
        assertThat(response.report().conclusion()).isEqualTo("다");

        ArgumentCaptor<LocationCompareInput> sent = ArgumentCaptor.forClass(LocationCompareInput.class);
        verify(ai).generateLocationCompareReport(sent.capture());
        String text = sent.getValue().toString();
        assertThat(text).doesNotContain("회사 근처", "자취방 후보", "36.33", "127.43", "중앙동", "GS25");
        assertThat(sent.getValue().a().safetyGrade()).isEqualTo("중");
        assertThat(sent.getValue().a().policeCountWithin500m()).isEqualTo(1);
    }

    @Test
    void 같은_위치를_두_번_고르면_AI를_부르지_않는다() {
        assertThatThrownBy(() -> service.compare(USER, new LocationCompareRequest(1L, 1L, null)))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.INVALID_INPUT);
        verify(ai, never()).generateLocationCompareReport(any());
    }

    @Test
    void 내_위치가_아니면_404() {
        assertThatThrownBy(() -> service.compare(USER, new LocationCompareRequest(1L, 99L, null)))
                .isInstanceOf(BusinessException.class)
                .extracting(e -> ((BusinessException) e).getErrorCode())
                .isEqualTo(ErrorCode.NOT_FOUND);
        verify(ai, never()).generateLocationCompareReport(any());
    }

    @Test
    void 총점이_같으면_TIE() {
        assertThat(LocationCompareService.better(70, 70)).isEqualTo(Better.TIE);
        assertThat(LocationCompareService.better(60, 70)).isEqualTo(Better.B);
    }

    private static LocationAnalyzeResponse result(int total) {
        CategoryAnalysis convenience = new CategoryAnalysis("CONVENIENCE", "편의점", 4,
                new NearestFacility(10L, "GS25", 36.333, 127.434), 120, DistanceType.WALK, false, 90);
        return new LocationAnalyzeResponse(36.3328, 127.4342, "3011051500", "중앙동",
                List.of(convenience), new SafetyResult(12, 1, SafetyGrade.MID, 60), total);
    }
}